package com.nanami.koishi.feature.tools.meme_maker.engine

data class NormalizedPoint(
    val x: Float,
    val y: Float
)

sealed interface MaskOperation {
    val points: List<NormalizedPoint>
    val radius: Float

    data class Paint(
        override val points: List<NormalizedPoint>,
        override val radius: Float
    ) : MaskOperation

    data class Erase(
        override val points: List<NormalizedPoint>,
        override val radius: Float
    ) : MaskOperation
}

data class ForegroundMask(
    val id: String,
    val operations: List<MaskOperation> = emptyList(),
    val feather: Float = 0f,
    val enabled: Boolean = true
)
