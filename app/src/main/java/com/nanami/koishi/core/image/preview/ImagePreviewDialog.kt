package com.nanami.koishi.core.image.preview

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.nanami.klickui.components.controls.KlickIconButton
import com.nanami.klickui.components.display.KlickLoadingIndicator
import com.nanami.klickui.components.foundation.KlickSurface
import com.nanami.klickui.components.foundation.KlickText
import com.nanami.klickui.components.foundation.KlickTextStyle
import com.nanami.klickui.components.overlays.KlickToastHost
import com.nanami.klickui.components.overlays.KlickToastTone
import com.nanami.klickui.components.overlays.rememberKlickToastHostState
import com.nanami.klickui.theme.KlickAccent
import com.nanami.klickui.theme.KlickTheme
import com.nanami.koishi.R
import com.nanami.koishi.core.data.cache.TempImageStore
import com.nanami.koishi.core.util.AlbumFolders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 可在多个工具中复用的全屏手势放大/缩小图片预览弹窗
 */
@Composable
fun ImagePreviewDialog(
    images: List<Any>,
    initialIndex: Int = 0,
    title: String? = null,
    albumFolder: String = AlbumFolders.ROOT,
    showSaveButton: Boolean = true,
    onIndexChanged: ((Int) -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    if (images.isEmpty()) {
        return
    }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val dialogToastHost = rememberKlickToastHostState()
    val resolvedTitle = title ?: stringResource(R.string.image_preview_title)
    val safeInitialIndex = initialIndex.coerceIn(0, images.size - 1)
    val pagerState = rememberPagerState(initialPage = safeInitialIndex) { images.size }

    // 监听页码切换，通知外部组件
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            onIndexChanged?.invoke(page)
        }
    }

    // 记录当前活跃页的缩放倍率，当放大时禁用 Pager 滑动，防止手势冲突
    var currentPageScale by remember { mutableFloatStateOf(1f) }
    var controlsVisible by remember { mutableStateOf(true) }

    LaunchedEffect(pagerState.currentPage) {
        currentPageScale = 1f
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f)),
            contentAlignment = Alignment.Center
        ) {
            // 水平滑动分页
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = images[page]
                ZoomableImagePage(
                    item = item,
                    isActive = page == pagerState.currentPage,
                    onScaleChanged = { scale ->
                        if (page == pagerState.currentPage) {
                            currentPageScale = scale
                        }
                    },
                    onToggleControls = {
                        controlsVisible = !controlsVisible
                    }
                )
            }

            // 顶部操作栏
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KlickIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.image_preview_close),
                        onClick = onDismissRequest,
                        size = 40.dp,
                        iconSize = 22.dp,
                        shape = CircleShape,
                        backgroundColor = Color.Black.copy(alpha = 0.6f),
                        iconTint = Color.White
                    )

                    Spacer(modifier = Modifier.size(12.dp))

                    val displayTitle = if (images.size > 1) {
                        "$resolvedTitle (${pagerState.currentPage + 1} / ${images.size})"
                    } else {
                        resolvedTitle
                    }

                    KlickText(
                        text = displayTitle,
                        color = Color.White,
                        style = KlickTextStyle.TitleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (showSaveButton) {
                        Spacer(modifier = Modifier.size(12.dp))

                        KlickIconButton(
                            icon = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.image_preview_save),
                            onClick = {
                                val currentItem = images.getOrNull(pagerState.currentPage)
                                if (currentItem != null) {
                                    coroutineScope.launch {
                                        val success = saveItemToGallery(context, currentItem, albumFolder)
                                        dialogToastHost.showToast(
                                            message = if (success) context.getString(R.string.image_preview_saved) else context.getString(R.string.image_preview_save_failed),
                                            tone = if (success) KlickToastTone.Success else KlickToastTone.Error
                                        )
                                    }
                                }
                            },
                            size = 40.dp,
                            iconSize = 20.dp,
                            shape = CircleShape,
                            backgroundColor = Color.Black.copy(alpha = 0.6f),
                            iconTint = Color.White
                        )

                        Spacer(modifier = Modifier.size(12.dp))

                        KlickIconButton(
                            icon = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.image_preview_share),
                            onClick = {
                                val currentItem = images.getOrNull(pagerState.currentPage)
                                if (currentItem != null) {
                                    coroutineScope.launch {
                                        val shareUri = buildShareUri(context, currentItem)
                                        val shared = shareUri != null && launchShare(context, shareUri)
                                        if (!shared) {
                                            dialogToastHost.showToast(
                                                message = context.getString(R.string.image_preview_share_failed),
                                                tone = KlickToastTone.Error
                                            )
                                        }
                                    }
                                }
                            },
                            size = 40.dp,
                            iconSize = 20.dp,
                            shape = CircleShape,
                            backgroundColor = Color.Black.copy(alpha = 0.6f),
                            iconTint = Color.White
                        )
                    }
                }
            }

            if (currentPageScale > 1.05f) {
                KlickSurface(
                    shape = CircleShape,
                    backgroundColor = Color.Black.copy(alpha = 0.72f),
                    contentColor = Color.White,
                    borderColor = Color.White.copy(alpha = 0.35f),
                    shadowEnabled = false,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 24.dp)
                ) {
                    KlickText(
                        text = String.format(LocalConfiguration.current.locales[0], "%.1fx", currentPageScale),
                        style = KlickTextStyle.LabelMedium,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            KlickToastHost(
                hostState = dialogToastHost,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            )
        }
    }
}

/**
 * 单图快速调用重载
 */
@Composable
fun ImagePreviewDialog(
    bitmap: Bitmap? = null,
    uri: Uri? = null,
    title: String? = null,
    albumFolder: String = AlbumFolders.ROOT,
    showSaveButton: Boolean = true,
    onDismissRequest: () -> Unit
) {
    val items = remember(bitmap, uri) {
        listOfNotNull(bitmap ?: uri)
    }
    ImagePreviewDialog(
        images = items,
        initialIndex = 0,
        title = title,
        albumFolder = albumFolder,
        showSaveButton = showSaveButton,
        onDismissRequest = onDismissRequest
    )
}

/**
 * 单张具备手势缩放、双击缩放和平移能力的页面
 */
@Composable
private fun ZoomableImagePage(
    item: Any,
    isActive: Boolean,
    onScaleChanged: (Float) -> Unit,
    onToggleControls: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val dialogToastHost = rememberKlickToastHostState()
    val isRemoteUrl = item is String && item.startsWith("http")
    var loadedBitmap by remember(item) { mutableStateOf((item as? Bitmap)) }
    var isLoading by remember(item) { mutableStateOf(loadedBitmap == null && (item is Uri || isRemoteUrl)) }

    LaunchedEffect(item) {
        if (loadedBitmap == null && item is Uri) {
            isLoading = true
            withContext(Dispatchers.IO) {
                loadedBitmap = decodeSampledBitmapFromUri(context, item)
                isLoading = false
            }
        } else if (loadedBitmap == null && item is String && item.startsWith("http")) {
            isLoading = true
            withContext(Dispatchers.IO) {
                loadedBitmap = decodeSampledBitmapFromUrl(context, item)
                isLoading = false
            }
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val scaleAnim = remember { Animatable(1f) }
    val offsetXAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(0f) }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var animationJob by remember { mutableStateOf<Job?>(null) }

    // 当页面变为非当前页或完全离屏时，重置缩放和偏移至初始状态
    LaunchedEffect(isActive) {
        if (!isActive) {
            animationJob?.cancel()
            scale = 1f
            offsetX = 0f
            offsetY = 0f
            onScaleChanged(1f)
        }
    }

    // 动态计算在特定倍率下的真实可移动极值边界（基于容器尺寸与图片实际渲染尺寸，严禁写死数值）
    val calculateMaxOffsets: (Float) -> Pair<Float, Float> = { currentScale ->
        val bmp = loadedBitmap
        if (bmp == null || containerSize.width == 0 || containerSize.height == 0) {
            0f to 0f
        } else {
            val bmpW = bmp.width.toFloat()
            val bmpH = bmp.height.toFloat()
            val boxW = containerSize.width.toFloat()
            val boxH = containerSize.height.toFloat()

            val scaleFit = min(boxW / bmpW, boxH / bmpH)
            val fittedW = bmpW * scaleFit
            val fittedH = bmpH * scaleFit

            val scaledW = fittedW * currentScale
            val scaledH = fittedH * currentScale

            val maxOffsetX = max(0f, (scaledW - boxW) / 2f)
            val maxOffsetY = max(0f, (scaledH - boxH) / 2f)
            maxOffsetX to maxOffsetY
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            // 分层手势：由 detectTapGestures 处理单击（切换操作栏）与双击（平滑动画过渡）
            .pointerInput(containerSize, loadedBitmap) {
                detectTapGestures(
                    onTap = {
                        onToggleControls()
                    },
                    onDoubleTap = { tapPos ->
                        animationJob?.cancel()
                        animationJob = coroutineScope.launch {
                            val currentScale = scale
                            val (maxOffX, maxOffY) = calculateMaxOffsets(2.5f)
                            scaleAnim.snapTo(scale)
                            offsetXAnim.snapTo(offsetX)
                            offsetYAnim.snapTo(offsetY)
                            if (currentScale > 1.05f) {
                                // 处于放大状态：双击平滑恢复到 1.0x 全局居中视图
                                launch {
                                    scaleAnim.animateTo(1f, tween(250)) {
                                        scale = value
                                        onScaleChanged(value)
                                    }
                                }
                                launch {
                                    offsetXAnim.animateTo(0f, tween(250)) {
                                        offsetX = value
                                    }
                                }
                                launch {
                                    offsetYAnim.animateTo(0f, tween(250)) {
                                        offsetY = value
                                    }
                                }
                            } else {
                                // 1.0x 状态：双击平滑过渡至 2.5x 并围绕触控点锚定
                                val targetScale = 2.5f
                                val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                                val targetOffsetX = (-(tapPos.x - center.x) * (targetScale - 1f)).coerceIn(-maxOffX, maxOffX)
                                val targetOffsetY = (-(tapPos.y - center.y) * (targetScale - 1f)).coerceIn(-maxOffY, maxOffY)
                                launch {
                                    scaleAnim.animateTo(targetScale, tween(250)) {
                                        scale = value
                                        onScaleChanged(value)
                                    }
                                }
                                launch {
                                    offsetXAnim.animateTo(targetOffsetX, tween(250)) {
                                        offsetX = value
                                    }
                                }
                                launch {
                                    offsetYAnim.animateTo(targetOffsetY, tween(250)) {
                                        offsetY = value
                                    }
                                }
                            }
                        }
                    }
                )
            }
            // 变换手势：处理双指缩放（围绕双指几何中心）与单指大图平移及边缘滑动切页透传
            .pointerInput(containerSize, loadedBitmap) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    animationJob?.cancel()

                    while (true) {
                        val event = awaitPointerEvent()
                        val activePointers = event.changes.filter { it.pressed }
                        if (activePointers.isEmpty()) break

                        val currentScale = scale
                        val currentOffsetX = offsetX
                        val currentOffsetY = offsetY

                        if (activePointers.size >= 2) {
                            // 双指手势：围绕双指几何中心锚定缩放与平移
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)

                            val newScale = (currentScale * zoomChange).coerceIn(0.7f, 5f)
                            val (newMaxX, newMaxY) = calculateMaxOffsets(newScale)

                            val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                            val centroidRel = centroid - center

                            val scaleRatio = if (currentScale > 0f) newScale / currentScale else 1f
                            val newX = (currentOffsetX * scaleRatio + centroidRel.x * (1f - scaleRatio) + panChange.x).coerceIn(-newMaxX, newMaxX)
                            val newY = (currentOffsetY * scaleRatio + centroidRel.y * (1f - scaleRatio) + panChange.y).coerceIn(-newMaxY, newMaxY)

                            scale = newScale
                            offsetX = newX
                            offsetY = newY
                            onScaleChanged(newScale)

                            // 消费双指事件，保证多指缩放不被外层干扰
                            event.changes.forEach { it.consume() }
                        } else if (activePointers.size == 1) {
                            // 单指手势
                            val pointer = activePointers[0]
                            val panChange = pointer.position - pointer.previousPosition

                            if (currentScale <= 1.05f) {
                                // 1.0x 视图：不消费任何单指滑动，让外层 HorizontalPager 自由翻页
                            } else {
                                // 放大状态：动态判断是否达到水平/垂直真实可移动边缘
                                val (maxX, maxY) = calculateMaxOffsets(currentScale)

                                var canPanX = false
                                if (panChange.x > 0f) {
                                    // 向右平移：尚未到达最左边缘（offset.x < maxX）
                                    canPanX = currentOffsetX < maxX - 0.5f
                                } else if (panChange.x < 0f) {
                                    // 向左平移：尚未到达最右边缘（offset.x > -maxX）
                                    canPanX = currentOffsetX > -maxX + 0.5f
                                }

                                var canPanY = false
                                if (panChange.y > 0f) {
                                    canPanY = currentOffsetY < maxY - 0.5f
                                } else if (panChange.y < 0f) {
                                    canPanY = currentOffsetY > -maxY + 0.5f
                                }

                                if (canPanX || canPanY) {
                                    val newX = if (canPanX) (currentOffsetX + panChange.x).coerceIn(-maxX, maxX) else currentOffsetX
                                    val newY = if (canPanY) (currentOffsetY + panChange.y).coerceIn(-maxY, maxY) else currentOffsetY

                                    scale = currentScale
                                    offsetX = newX
                                    offsetY = newY

                                    // 如果在水平可移动范围内，或主要是垂直拖拽，消费位移
                                    if (canPanX || abs(panChange.y) > abs(panChange.x)) {
                                        pointer.consume()
                                    }
                                } else {
                                    // 水平平移已达到极值边界且用户继续往边缘方向滑动：
                                    // 绝不消费该水平位移，自然透传给外层 HorizontalPager 进行切页！
                                }
                            }
                        }
                    }

                    // 手指离开屏幕后，若缩放倍率小于 1.0x 或因平移略微越界，平滑回弹
                    if (scale < 1f) {
                        animationJob = coroutineScope.launch {
                            scaleAnim.snapTo(scale)
                            offsetXAnim.snapTo(offsetX)
                            offsetYAnim.snapTo(offsetY)
                            launch {
                                scaleAnim.animateTo(1f, tween(200)) {
                                    scale = value
                                    onScaleChanged(value)
                                }
                            }
                            launch {
                                offsetXAnim.animateTo(0f, tween(200)) {
                                    offsetX = value
                                }
                            }
                            launch {
                                offsetYAnim.animateTo(0f, tween(200)) {
                                    offsetY = value
                                }
                            }
                        }
                    } else {
                        val (maxX, maxY) = calculateMaxOffsets(scale)
                        val clampedX = offsetX.coerceIn(-maxX, maxX)
                        val clampedY = offsetY.coerceIn(-maxY, maxY)
                        if (clampedX != offsetX || clampedY != offsetY) {
                            animationJob = coroutineScope.launch {
                                offsetXAnim.snapTo(offsetX)
                                offsetYAnim.snapTo(offsetY)
                                launch {
                                    offsetXAnim.animateTo(clampedX, tween(150)) {
                                        offsetX = value
                                    }
                                }
                                launch {
                                    offsetYAnim.animateTo(clampedY, tween(150)) {
                                        offsetY = value
                                    }
                                }
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                },
            contentAlignment = Alignment.Center
        ) {
            if (loadedBitmap != null) {
                Image(
                    bitmap = loadedBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            } else if (isLoading) {
                KlickLoadingIndicator(
                    size = 42.dp,
                    strokeWidth = 3.5.dp,
                    accent = KlickAccent.Yellow,
                    trackColor = Color.White.copy(alpha = 0.2f),
                    borderColor = Color.White.copy(alpha = 0.5f)
                )
            } else {
                KlickText(
                    text = stringResource(R.string.image_preview_load_failed),
                    color = Color.White.copy(alpha = 0.7f),
                    style = KlickTextStyle.TitleMedium
                )
            }
        }
    }
}

/**
 * 依据屏幕物理分辨率按需降采样解码网络图片，避免大图 OOM 并复用与本地图一致的手势体验
 */
private suspend fun decodeSampledBitmapFromUrl(context: Context, url: String): Bitmap? {
    return try {
        val displayMetrics = context.resources.displayMetrics
        val reqWidth = displayMetrics.widthPixels
        val reqHeight = displayMetrics.heightPixels

        val request = ImageRequest.Builder(context)
            .data(url)
            .size(reqWidth * 2, reqHeight * 2)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .build()

        val result = context.imageLoader.execute(request)
        (result as? SuccessResult)?.drawable?.toBitmap()
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

/**
 * 依据屏幕物理分辨率按需降采样解码大图 Uri，有效避免 OOM 崩溃
 */
private fun decodeSampledBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val displayMetrics = context.resources.displayMetrics
        val reqWidth = displayMetrics.widthPixels
        val reqHeight = displayMetrics.heightPixels

        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }

        val rawWidth = options.outWidth
        val rawHeight = options.outHeight
        if (rawWidth <= 0 || rawHeight <= 0) return null

        var inSampleSize = 1
        // 允许保留至多 2 倍屏幕分辨率，兼顾双击缩放清晰度与内存开销
        if (rawWidth > reqWidth * 2 || rawHeight > reqHeight * 2) {
            val halfWidth = rawWidth / 2
            val halfHeight = rawHeight / 2
            while ((halfWidth / inSampleSize) >= reqWidth || (halfHeight / inSampleSize) >= reqHeight) {
                inSampleSize *= 2
            }
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

/**
 * 通用图片保存至系统相册 (适配 Android 10+ / API 29+ Scoped Storage 与 MediaStore IS_PENDING 机制)
 */
private suspend fun saveItemToGallery(context: Context, item: Any, albumFolder: String): Boolean = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())

        val mimeType: String
        val extension: String
        if (item is Uri) {
            val type = resolver.getType(item)
            mimeType = if (!type.isNullOrBlank() && type.startsWith("image/")) type else "image/png"
            extension = when (mimeType) {
                "image/jpeg", "image/jpg" -> "jpg"
                "image/webp" -> "webp"
                "image/gif" -> "gif"
                else -> "png"
            }
        } else if (item is String && item.startsWith("http")) {
            mimeType = "image/jpeg"
            extension = "jpg"
        } else {
            mimeType = "image/png"
            extension = "png"
        }

        val filename = "IMG_$timeStamp.$extension"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + albumFolder)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val targetUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false

        val success = try {
            resolver.openOutputStream(targetUri)?.use { os ->
                when (item) {
                    is Uri -> {
                        // 若输入源已是 Uri，直接通过流转存，避免解码为 Bitmap 再压缩导致的内存浪费与画质损耗
                        resolver.openInputStream(item)?.use { input ->
                            input.copyTo(os)
                            true
                        } ?: false
                    }
                    is String -> {
                        val request = ImageRequest.Builder(context)
                            .data(item)
                            .allowHardware(false)
                            .build()
                        val result = context.imageLoader.execute(request)
                        val bitmap = (result as? SuccessResult)?.drawable?.toBitmap()
                            ?: decodeSampledBitmapFromUrl(context, item)
                        if (bitmap != null) {
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, os)
                            true
                        } else {
                            false
                        }
                    }
                    is Bitmap -> {
                        item.compress(Bitmap.CompressFormat.PNG, 100, os)
                        true
                    }
                    else -> false
                }
            } ?: false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }

        if (success) {
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(targetUri, values, null, null)
            true
        } else {
            resolver.delete(targetUri, null, null)
            false
        }
    } catch (e: Exception) {
        e.printStackTrace()
        false
    }
}

private suspend fun buildShareUri(context: Context, item: Any): Uri? = withContext(Dispatchers.IO) {
    try {
        when (item) {
            is Bitmap -> writeShareFile(context, item, Bitmap.CompressFormat.PNG, "png")
            is Uri -> item
            is String -> {
                val bitmap = decodeSampledBitmapFromUrl(context, item) ?: return@withContext null
                writeShareFile(context, bitmap, Bitmap.CompressFormat.JPEG, "jpg")
            }
            else -> null
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun writeShareFile(
    context: Context,
    bitmap: Bitmap,
    format: Bitmap.CompressFormat,
    extension: String
): Uri {
    val file = TempImageStore.newFile(context, "share", extension)
    file.outputStream().use { bitmap.compress(format, 95, it) }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun launchShare(context: Context, uri: Uri): Boolean = runCatching {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/*"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, context.getString(R.string.image_preview_share_chooser))
    if (context !is Activity) {
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}.isSuccess