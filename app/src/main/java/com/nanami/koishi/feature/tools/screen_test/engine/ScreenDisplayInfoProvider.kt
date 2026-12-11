package com.nanami.koishi.feature.tools.screen_test.engine

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.WindowManager

interface ScreenDisplayInfoProvider {
    fun collect(): ScreenDisplayInfo
}

class AndroidScreenDisplayInfoProvider(
    private val context: Context
) : ScreenDisplayInfoProvider {

    override fun collect(): ScreenDisplayInfo {
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            val metrics = context.resources.displayMetrics
            val activeMode = display?.mode

            val (widthPx, heightPx) = when {
                activeMode != null -> activeMode.physicalWidth to activeMode.physicalHeight
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                    val bounds = wm?.maximumWindowMetrics?.bounds
                    if (bounds != null) bounds.width() to bounds.height()
                    else metrics.widthPixels to metrics.heightPixels
                }
                else -> metrics.widthPixels to metrics.heightPixels
            }

            val supportedModes = display?.supportedModes
                ?.map { mode ->
                    DisplayModeSpec(
                        modeId = mode.modeId,
                        widthPx = mode.physicalWidth,
                        heightPx = mode.physicalHeight,
                        refreshRateHz = mode.refreshRate
                    )
                }
                ?.sortedWith(compareBy({ it.widthPx }, { it.heightPx }, { it.refreshRateHz }))
                .orEmpty()

            ScreenDisplayInfo(
                widthPx = widthPx,
                heightPx = heightPx,
                densityDpi = metrics.densityDpi,
                densityScale = metrics.density,
                xdpi = metrics.xdpi,
                ydpi = metrics.ydpi,
                currentRefreshRateHz = activeMode?.refreshRate ?: display?.refreshRate ?: 0f,
                activeModeId = activeMode?.modeId,
                supportedModes = supportedModes
            )
        } catch (_: Exception) {
            ScreenDisplayInfo()
        }
    }
}
