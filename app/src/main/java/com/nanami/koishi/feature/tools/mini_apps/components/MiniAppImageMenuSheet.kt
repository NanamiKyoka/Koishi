package com.nanami.koishi.feature.tools.mini_apps.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.overlays.KlickBottomDrawer
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.lists.KlickListItem
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R

/**
 * 长按网页图片弹出的操作菜单，data:/blob: 这类地址无法单独打开时只保留下载
 */
@Composable
fun MiniAppImageMenuSheet(
    visible: Boolean,
    imageUrl: String,
    canOpenDirectly: Boolean,
    onDismissRequest: () -> Unit,
    onOpenImage: () -> Unit,
    onDownloadImage: () -> Unit
) {
    KlickBottomDrawer(
        visible = visible,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.mini_apps_image_menu_title),
        subtitle = imageUrl
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(KlickTheme.spacing.gutterSm)
        ) {
            KlickListItem(
                headline = stringResource(R.string.mini_apps_image_open),
                enabled = canOpenDirectly,
                leading = {
                    KlickIconBadge(
                        icon = Icons.Rounded.OpenInBrowser,
                        accent = KlickAccent.Blue,
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                },
                onClick = onOpenImage
            )

            KlickListItem(
                headline = stringResource(R.string.mini_apps_image_download),
                leading = {
                    KlickIconBadge(
                        icon = Icons.Rounded.Download,
                        accent = KlickAccent.Mint,
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                },
                onClick = onDownloadImage
            )
        }
    }
}
