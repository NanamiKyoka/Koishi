package com.nanami.koishi.core.designsystem.theme

import com.nanami.klickui.theme.KlickAccent
import com.nanami.koishi.core.model.ToolCategory

fun ToolCategory.toKlickAccent(): KlickAccent = when (this) {
    ToolCategory.ALL -> KlickAccent.Primary
    ToolCategory.LIFE -> KlickAccent.Mint
    ToolCategory.IMAGE_APPS -> KlickAccent.Coral
    ToolCategory.FILE_APPS -> KlickAccent.Blue
    ToolCategory.TEXT_APPS -> KlickAccent.Yellow
    ToolCategory.DEVICE_APPS -> KlickAccent.Purple
    ToolCategory.CALCULATION -> KlickAccent.ElectricPurple
    ToolCategory.QUERY -> KlickAccent.Blue
    ToolCategory.OTHER -> KlickAccent.Mint
}
