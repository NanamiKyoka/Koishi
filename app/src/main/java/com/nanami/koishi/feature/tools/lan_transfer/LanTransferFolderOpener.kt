package com.nanami.koishi.feature.tools.lan_transfer

import android.content.Context
import com.nanami.koishi.core.util.FolderOpener
import com.nanami.koishi.feature.tools.lan_transfer.engine.transfer.ReceivedFileLocation

internal object LanTransferFolderOpener {

    fun open(context: Context, location: ReceivedFileLocation): Boolean =
        FolderOpener.open(context, location.folderUri)
}
