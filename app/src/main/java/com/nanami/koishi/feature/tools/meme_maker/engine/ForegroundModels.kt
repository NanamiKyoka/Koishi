package com.nanami.koishi.feature.tools.meme_maker.engine

import android.graphics.Bitmap

data class NormalizedPoint(
    val x: Float,
    val y: Float
)

data class VectorAnchor(
    val position: NormalizedPoint,
    val inHandle: NormalizedPoint? = null,
    val outHandle: NormalizedPoint? = null
)

enum class MaskFillRule {
    NON_ZERO,
    EVEN_ODD
}

data class VectorPath(
    val anchors: List<VectorAnchor> = emptyList(),
    val closed: Boolean = false,
    val fillRule: MaskFillRule = MaskFillRule.NON_ZERO
)

sealed interface MaskOperation {

    data class Paint(
        val points: List<NormalizedPoint>,
        val radius: Float
    ) : MaskOperation

    data class Erase(
        val points: List<NormalizedPoint>,
        val radius: Float
    ) : MaskOperation

    data class PenPath(
        val path: VectorPath,
        val erase: Boolean = false
    ) : MaskOperation

    data class SmartSelection(
        val mask: Bitmap,
        val erase: Boolean = false
    ) : MaskOperation
}

data class ForegroundMask(
    val id: String,
    val operations: List<MaskOperation> = emptyList(),
    val enabled: Boolean = true
)
