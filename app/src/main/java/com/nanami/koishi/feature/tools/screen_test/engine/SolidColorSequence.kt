package com.nanami.koishi.feature.tools.screen_test.engine

object SolidColorSequence {

    val colors: List<SolidColorItem> = listOf(
        SolidColorItem(id = "red", argb = 0xFFFF0000L, isDarkBackground = true),
        SolidColorItem(id = "green", argb = 0xFF00FF00L, isDarkBackground = false),
        SolidColorItem(id = "blue", argb = 0xFF0000FFL, isDarkBackground = true),
        SolidColorItem(id = "white", argb = 0xFFFFFFFFL, isDarkBackground = false),
        SolidColorItem(id = "black", argb = 0xFF000000L, isDarkBackground = true),
        SolidColorItem(id = "gray_50", argb = 0xFF808080L, isDarkBackground = true),
        SolidColorItem(id = "cyan", argb = 0xFF00FFFFL, isDarkBackground = false),
        SolidColorItem(id = "magenta", argb = 0xFFFF00FFL, isDarkBackground = false),
        SolidColorItem(id = "yellow", argb = 0xFFFFFF00L, isDarkBackground = false)
    )

    val totalCount: Int
        get() = colors.size

    fun normalizeIndex(index: Int, totalCount: Int = colors.size): Int {
        if (totalCount <= 0) return 0
        val mod = index % totalCount
        return if (mod < 0) mod + totalCount else mod
    }

    fun nextIndex(currentIndex: Int, totalCount: Int = colors.size): Int {
        if (totalCount <= 0) return 0
        return normalizeIndex(currentIndex + 1, totalCount)
    }

    fun previousIndex(currentIndex: Int, totalCount: Int = colors.size): Int {
        if (totalCount <= 0) return 0
        return normalizeIndex(currentIndex - 1, totalCount)
    }

    fun colorAt(index: Int): SolidColorItem {
        return colors[normalizeIndex(index, colors.size)]
    }

    fun progressFraction(index: Int, totalCount: Int = colors.size): Float {
        if (totalCount <= 0) return 0f
        val safeIndex = normalizeIndex(index, totalCount)
        return (safeIndex + 1).toFloat() / totalCount.toFloat()
    }
}
