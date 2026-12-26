package com.nanami.koishi.feature.tools.fake_detail.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ViewportMode {
    IOS,
    ANDROID,
    DESKTOP,
}

@Serializable
enum class ScreenPreset(
    val logicalWidth: Int,
    val logicalHeight: Int,
    val preferredDevice: ViewportMode?,
    val topCutout: TopCutoutStyle = TopCutoutStyle.ISLAND,
) {
    DEFAULT(360, 780, null, TopCutoutStyle.ISLAND),
    IPHONE_15(390, 844, ViewportMode.IOS, TopCutoutStyle.ISLAND),
    IPHONE_15_PRO(393, 852, ViewportMode.IOS, TopCutoutStyle.ISLAND),
    IPHONE_15_PRO_MAX(430, 932, ViewportMode.IOS, TopCutoutStyle.ISLAND),
    IPHONE_X(375, 812, ViewportMode.IOS, TopCutoutStyle.NOTCH),
    IPHONE_SE(375, 667, ViewportMode.IOS, TopCutoutStyle.NONE),
    GALAXY_S24(360, 780, ViewportMode.ANDROID, TopCutoutStyle.PUNCH_HOLE),
    PIXEL_8(412, 915, ViewportMode.ANDROID, TopCutoutStyle.PUNCH_HOLE),
    GALAXY_A54(384, 854, ViewportMode.ANDROID, TopCutoutStyle.PUNCH_HOLE),
    ANDROID_800(360, 800, ViewportMode.ANDROID, TopCutoutStyle.PUNCH_HOLE),
    CUSTOM(360, 780, null, TopCutoutStyle.ISLAND),
}

@Serializable
enum class TopCutoutStyle {
    ISLAND,
    NOTCH,
    PUNCH_HOLE,
    NONE,
}

@Serializable
enum class AndroidBrand {
    DEFAULT,
    SAMSUNG,
    XIAOMI,
    PIXEL,
    ONEPLUS,
    OPPO,
    VIVO,
    REALME,
    MOTOROLA,
    NOTHING,
    HUAWEI,
}

@Serializable
enum class NetworkType {
    FIVE_G,
    FIVE_G_PLUS,
    FOUR_G,
    THREE_G,
    TWO_G,
    WIFI,
    AIRPLANE,
    NONE,
}

@Serializable
enum class CanvasFontFamily {
    DEFAULT,
    SYSTEM,
    SANS_SERIF,
    SERIF,
    MONOSPACE,
}

@Serializable
data class StatusBarConfig(
    val clockTime: String = "09:41",
    val is24Hour: Boolean = true,
    val networkType: NetworkType = NetworkType.FIVE_G,
    val dualSim: Boolean = false,
    val sim1Signal: Int = 4,
    val sim2Signal: Int = 4,
    val batteryPercent: Int = 82,
    val isCharging: Boolean = false,
    val showBatteryPercent: Boolean = true,
    val showLocation: Boolean = false,
    val showSilent: Boolean = false,
)

@Serializable
data class DisplaySettings(
    val viewport: ViewportMode = ViewportMode.IOS,
    val isDark: Boolean = false,
    val screenPreset: ScreenPreset = ScreenPreset.DEFAULT,
    val customWidth: Int = 360,
    val customHeight: Int = 780,
    val androidBrand: AndroidBrand = AndroidBrand.DEFAULT,
    val statusBar: StatusBarConfig = StatusBarConfig(),
    val hideStatusBar: Boolean = false,
    val hideFooter: Boolean = false,
    val showKeyboard: Boolean = false,
    val keyboardDraft: String = "",
    val fontFamily: CanvasFontFamily = CanvasFontFamily.DEFAULT,
    val fontSizePx: Int = 15,
) {
    fun resolvedLogicalSize(): Pair<Int, Int> {
        if (viewport == ViewportMode.DESKTOP) return 1100 to 680
        return when (screenPreset) {
            ScreenPreset.DEFAULT -> if (viewport == ViewportMode.ANDROID) 360 to 800 else 360 to 780
            ScreenPreset.CUSTOM -> customWidth.coerceIn(300, 430) to customHeight.coerceIn(480, 1400)
            else -> screenPreset.logicalWidth to screenPreset.logicalHeight
        }
    }

    fun resolvedFontScale(): Float = (fontSizePx.coerceIn(10, 25) / 15f)
}

@Serializable
enum class AvatarType {
    DEFAULT,
    ALPHABET,
    IMAGE,
}

@Serializable
data class AvatarSpec(
    val type: AvatarType = AvatarType.DEFAULT,
    val colorHex: String = "#5B8DEF",
    val imageId: String? = null,
)

@Serializable
enum class IosBackgroundKind {
    NONE,
    COLOR,
    SKY,
    WATER,
    AURORA,
    PHOTO,
}

@Serializable
data class IosBackgroundSpec(
    val kind: IosBackgroundKind = IosBackgroundKind.NONE,
    val variant: String = "clear",
    val colorHex: String = "#7A5AF8",
    val color2Hex: String = "#FF9F0A",
    val imageId: String? = null,
)

@Serializable
enum class ExportFormat(val mimeType: String, val extension: String) {
    PNG("image/png", "png"),
    JPEG("image/jpeg", "jpg"),
    WEBP("image/webp", "webp"),
}

@Serializable
enum class ExportRange {
    FULL_LENGTH,
    VIEWPORT_SCREEN,
}

@Serializable
data class ExportOptions(
    val format: ExportFormat = ExportFormat.PNG,
    val quality: Int = 95,
    val range: ExportRange = ExportRange.FULL_LENGTH,
    val includeDeviceFrame: Boolean = false,
)
