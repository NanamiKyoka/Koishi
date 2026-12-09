package com.nanami.koishi.core.image.picker

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import com.nanami.klickui.components.foundation.KlickIcon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickStatusBadge
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R

@Composable
fun ImageSourceCard(
    title: String,
    subTitle: String,
    badgeColor: Color,
    bitmap: Bitmap?,
    placeholderText: String,
    onPick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KlickTheme.colors
    val spacing = KlickTheme.spacing
    val previewShape = KlickTheme.shapes.small

    KlickSurface(
        modifier = modifier,
        shape = KlickTheme.shapes.large,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(spacing.gutterMd)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KlickStatusBadge(
                    text = title,
                    backgroundColor = badgeColor
                )
                if (bitmap != null) {
                    KlickIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.image_source_clear),
                        size = 26.dp,
                        iconSize = 14.dp,
                        backgroundColor = colors.canvas,
                        iconTint = colors.accents.coral,
                        onClick = onClear
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.gutterXs))

            KlickText(
                text = subTitle,
                style = KlickTextStyle.LabelSmall,
                muted = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = spacing.gutterSm)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .clip(previewShape)
                    .background(colors.canvas)
                    .border(
                        width = KlickTheme.elevation.borderWidth,
                        color = colors.outline,
                        shape = previewShape
                    )
                    .clickable(onClick = onPick),
                contentAlignment = Alignment.Center
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        KlickIcon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        KlickText(
                            text = placeholderText,
                            style = KlickTextStyle.LabelSmall,
                            muted = true
                        )
                    }
                }
            }

            if (bitmap != null) {
                KlickText(
                    text = "${bitmap.width}×${bitmap.height}",
                    style = KlickTextStyle.LabelSmall,
                    muted = true,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
