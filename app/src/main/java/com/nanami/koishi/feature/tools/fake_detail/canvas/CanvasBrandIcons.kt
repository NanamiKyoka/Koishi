package com.nanami.koishi.feature.tools.fake_detail.canvas

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nanami.koishi.R
import com.nanami.koishi.feature.tools.fake_detail.core.model.BrandId
import com.nanami.koishi.feature.tools.fake_detail.registry.FakeDetailRegistry

enum class FakeDetailUiIcon(@DrawableRes val resId: Int) {
    ARROW_BIG_UP(R.drawable.ic_fake_detail_ui_arrow_big_up),
    ARROW_LEFT(R.drawable.ic_fake_detail_ui_arrow_left),
    ARROW_UP_RIGHT(R.drawable.ic_fake_detail_ui_arrow_up_right),
    BELL_OFF(R.drawable.ic_fake_detail_ui_bell_off),
    BOT(R.drawable.ic_fake_detail_ui_bot),
    CAMERA(R.drawable.ic_fake_detail_ui_camera),
    CHAT(R.drawable.ic_fake_detail_ui_chat),
    CHECK(R.drawable.ic_fake_detail_ui_check),
    CHEVRON_DOWN(R.drawable.ic_fake_detail_ui_chevron_down),
    CHEVRON_LEFT(R.drawable.ic_fake_detail_ui_chevron_left),
    CHEVRON_RIGHT(R.drawable.ic_fake_detail_ui_chevron_right),
    CIRCLE_ALERT(R.drawable.ic_fake_detail_ui_circle_alert),
    CIRCLE_PLUS(R.drawable.ic_fake_detail_ui_circle_plus),
    CLOCK(R.drawable.ic_fake_detail_ui_clock),
    COPY(R.drawable.ic_fake_detail_ui_copy),
    DELETE(R.drawable.ic_fake_detail_ui_delete),
    EAR(R.drawable.ic_fake_detail_ui_ear),
    EDIT(R.drawable.ic_fake_detail_ui_edit),
    FILE(R.drawable.ic_fake_detail_ui_file),
    FOLDER(R.drawable.ic_fake_detail_ui_folder),
    GIFT(R.drawable.ic_fake_detail_ui_gift),
    IMAGE(R.drawable.ic_fake_detail_ui_image),
    LAPTOP(R.drawable.ic_fake_detail_ui_laptop),
    LINK(R.drawable.ic_fake_detail_ui_link),
    LOCK(R.drawable.ic_fake_detail_ui_lock),
    MAP_PIN(R.drawable.ic_fake_detail_ui_map_pin),
    MENU(R.drawable.ic_fake_detail_ui_menu),
    MIC(R.drawable.ic_fake_detail_ui_mic),
    MINUS(R.drawable.ic_fake_detail_ui_minus),
    MORE_HORIZ(R.drawable.ic_fake_detail_ui_more_horiz),
    MORE_VERT(R.drawable.ic_fake_detail_ui_more_vert),
    MUSIC(R.drawable.ic_fake_detail_ui_music),
    NAVIGATION(R.drawable.ic_fake_detail_ui_navigation),
    NEW_CHAT(R.drawable.ic_fake_detail_ui_new_chat),
    PAUSE(R.drawable.ic_fake_detail_ui_pause),
    PHONE(R.drawable.ic_fake_detail_ui_phone),
    PLANE(R.drawable.ic_fake_detail_ui_plane),
    PLAY(R.drawable.ic_fake_detail_ui_play),
    PLUS(R.drawable.ic_fake_detail_ui_plus),
    REFRESH(R.drawable.ic_fake_detail_ui_refresh),
    SEARCH(R.drawable.ic_fake_detail_ui_search),
    SEND_UP(R.drawable.ic_fake_detail_ui_send_up),
    SHARE(R.drawable.ic_fake_detail_ui_share),
    SIDEBAR(R.drawable.ic_fake_detail_ui_sidebar),
    SMILE(R.drawable.ic_fake_detail_ui_smile),
    SPARKLES(R.drawable.ic_fake_detail_ui_sparkles),
    STOP(R.drawable.ic_fake_detail_ui_stop),
    TERMINAL(R.drawable.ic_fake_detail_ui_terminal),
    THINK(R.drawable.ic_fake_detail_ui_think),
    THUMB_DOWN(R.drawable.ic_fake_detail_ui_thumb_down),
    THUMB_UP(R.drawable.ic_fake_detail_ui_thumb_up),
    TRIANGLE_ALERT(R.drawable.ic_fake_detail_ui_triangle_alert),
    TWO_BAR_MENU(R.drawable.ic_fake_detail_ui_two_bar_menu),
    USER(R.drawable.ic_fake_detail_ui_user),
    VIDEO(R.drawable.ic_fake_detail_ui_video),
    VOICE_WAVE(R.drawable.ic_fake_detail_ui_voice_wave),
    WIFI(R.drawable.ic_fake_detail_ui_wifi),
    ZAP(R.drawable.ic_fake_detail_ui_zap),
}

@Composable
fun FakeDetailVectorIcon(
    @DrawableRes resId: Int,
    tint: Color? = null,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        colorFilter = tint?.let(ColorFilter::tint),
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}

@Composable
fun FakeDetailIcon(
    icon: FakeDetailUiIcon,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    FakeDetailVectorIcon(
        resId = icon.resId,
        tint = tint,
        modifier = modifier.size(size),
    )
}

@Composable
fun BrandLogoGlyph(
    brandId: BrandId,
    tint: Color,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier,
) {
    val spec = FakeDetailRegistry.brandOf(brandId)
    FakeDetailVectorIcon(
        resId = spec.brandIconRes,
        tint = if (spec.tintBrandIcon) tint else null,
        modifier = modifier.size(size),
    )
}
