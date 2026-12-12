package com.nanami.koishi.feature.tools.app_manager.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickIcon
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.app_manager.engine.AppPackageLogic
import com.nanami.koishi.feature.tools.app_manager.engine.InstalledAppInfo

@Composable
fun AppListItemCard(
    app: InstalledAppInfo,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val elevation = KlickTheme.elevation
    val shape = KlickTheme.shapes.small

    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
        value = loadIcon(app.packageName)
    }

    val sizeLabel = AppPackageLogic.formatFileSize(app.totalApkSizeBytes)
    val supportingText = "${app.packageName}\nv${app.versionName} · $sizeLabel"

    KlickListItem(
        headline = app.appName,
        supportingText = supportingText,
        supportingMaxLines = 2,
        leading = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(colors.surfaceSubtle, shape)
                    .border(elevation.borderWidth, colors.outline, shape)
                    .clip(shape),
                contentAlignment = Alignment.Center
            ) {
                val bitmap = iconBitmap
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = app.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                    )
                } else {
                    KlickIcon(
                        imageVector = Icons.Rounded.Android,
                        contentDescription = null,
                        tint = colors.onSurfaceMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        trailing = if (app.isSplitApk) {
            {
                KlickStatusBadge(
                    text = stringResource(R.string.app_manager_badge_split),
                    accent = KlickAccent.Yellow
                )
            }
        } else {
            null
        },
        onClick = onClick,
        modifier = modifier
    )
}
