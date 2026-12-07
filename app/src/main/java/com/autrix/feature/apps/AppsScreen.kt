package com.autrix.feature.apps

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.autrix.core.design.AutrixButton
import com.autrix.core.design.AutrixIcon
import com.autrix.core.design.AutrixIcons
import com.autrix.core.design.AutrixTheme
import com.autrix.core.design.AutrixType
import com.autrix.core.design.GlassPanel
import com.autrix.core.design.rememberPressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LaunchableApp(val label: String, val packageName: String, val activityName: String, val icon: ImageBitmap?)

/** All apps with a launcher entry, except AUTRIX itself. */
fun loadLaunchableApps(context: Context): List<LaunchableApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val infos = if (Build.VERSION.SDK_INT >= 33) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
    }
    return infos
        .filter { it.activityInfo.packageName != context.packageName }
        .map { info ->
            LaunchableApp(
                label = info.loadLabel(pm).toString(),
                packageName = info.activityInfo.packageName,
                activityName = info.activityInfo.name,
                icon = runCatching { info.loadIcon(pm).toBitmap(128, 128).asImageBitmap() }.getOrNull(),
            )
        }
        .sortedBy { it.label.lowercase() }
}

@Composable
fun AppsScreen(onBack: () -> Unit) {
    val c = AutrixTheme.colors
    val context = LocalContext.current
    val apps by produceState<List<LaunchableApp>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { runCatching { loadLaunchableApps(context) }.getOrDefault(emptyList()) }
    }
    var error by remember { mutableStateOf<String?>(null) }

    val short = com.autrix.core.design.LocalShortScreen.current
    Box(Modifier.fillMaxSize().padding(horizontal = if (short) 16.dp else 24.dp, vertical = if (short) 4.dp else 8.dp)) {
        GlassPanel(Modifier.fillMaxSize(), contentPadding = if (short) 12.dp else 20.dp) {
            Column(Modifier.fillMaxSize()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    AutrixButton("Home", onClick = onBack, primary = false, icon = AutrixIcons.Back)
                    Text("ALL APPS", style = AutrixType.Label.copy(fontSize = AutrixType.Title.fontSize), color = c.ink)
                }
                if (error != null) Text(error!!, style = AutrixType.Caption, color = c.warning, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(if (short) 8.dp else 16.dp))
                when (val list = apps) {
                    null -> Text("Loading apps…", style = AutrixType.Body, color = c.muted)
                    emptyList<LaunchableApp>() -> Text("No other apps found on this head unit.", style = AutrixType.Body, color = c.muted)
                    else -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(128.dp),
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(list, key = { it.packageName + "/" + it.activityName }) { app ->
                            AppTile(app) {
                                error = try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_MAIN)
                                            .addCategory(Intent.CATEGORY_LAUNCHER)
                                            .setClassName(app.packageName, app.activityName)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
                                    )
                                    null
                                } catch (e: ActivityNotFoundException) {
                                    "${app.label} could not be opened. It may have been removed."
                                } catch (e: SecurityException) {
                                    "${app.label} does not allow being opened from a launcher."
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppTile(app: LaunchableApp, onClick: () -> Unit) {
    val c = AutrixTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.94f)
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = "Open ${app.label}", onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (app.icon != null) {
            Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(64.dp))
        } else {
            AutrixIcon(AutrixIcons.Apps, null, c.muted, size = 64.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(app.label, style = AutrixType.BodySmall, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}
