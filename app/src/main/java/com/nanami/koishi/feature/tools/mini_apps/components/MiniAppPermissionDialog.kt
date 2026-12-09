package com.nanami.koishi.feature.tools.mini_apps.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.display.KlickIconBadge
import com.nanami.klickui.components.overlays.KlickDialogActions
import com.nanami.klickui.components.overlays.KlickModalDialog
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.mini_apps.engine.MiniAppWebPermission

@Composable
fun MiniAppPermissionDialog(
    visible: Boolean,
    permissions: List<MiniAppWebPermission>,
    onAllow: () -> Unit,
    onDeny: () -> Unit
) {
    val spacing = KlickTheme.spacing

    KlickModalDialog(
        visible = visible,
        onDismissRequest = onDeny,
        title = stringResource(R.string.mini_apps_permission_title),
        subtitle = stringResource(R.string.mini_apps_permission_desc),
        actions = KlickDialogActions(
            confirmText = stringResource(R.string.mini_apps_permission_allow),
            dismissText = stringResource(R.string.mini_apps_permission_deny),
            confirmAccent = KlickAccent.Mint,
            onConfirm = onAllow,
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.gutterSm)
        ) {
            permissions.forEach { permission ->
                KlickSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = KlickTheme.shapes.small,
                    backgroundColor = KlickTheme.colors.canvas,
                    shadowEnabled = false,
                    contentPadding = PaddingValues(
                        horizontal = spacing.gutterMd,
                        vertical = spacing.gutterSm
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KlickIconBadge(
                            icon = permission.icon(),
                            accent = KlickAccent.Blue,
                            size = 32.dp,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(spacing.gutterSm))
                        KlickText(
                            text = stringResource(permission.labelRes),
                            style = KlickTextStyle.TitleMedium
                        )
                    }
                }
            }
        }
    }
}

private fun MiniAppWebPermission.icon(): ImageVector = when (this) {
    MiniAppWebPermission.CAMERA -> Icons.Rounded.PhotoCamera
    MiniAppWebPermission.MICROPHONE -> Icons.Rounded.Mic
    MiniAppWebPermission.LOCATION -> Icons.Rounded.MyLocation
}
