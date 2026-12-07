package eu.kanade.presentation.reader

internal data class PanelixOcrTile(
    val top: Int,
    val bottom: Int,
    val coreTop: Int,
    val coreBottom: Int,
    val sample: Int,
) {
    fun owns(centerY: Double): Boolean = centerY >= coreTop && centerY < coreBottom
}

/** Plan vertical regions with bounded decoded dimensions and overlapping context. */
internal fun panelixOcrTiles(width: Int, height: Int): List<PanelixOcrTile> {
    require(width > 0 && height > 0)
    var sample = 1
    while (width.toLong() > 2048L * sample) {
        sample *= 2
    }
    require(width / sample >= 160)
    val coreSize = 1536L * sample
    val margin = 256L * sample
    val count = (height.toLong() + coreSize - 1) / coreSize
    require(count <= 128)
    return List(count.toInt()) { index ->
        val coreTop = index * coreSize
        val coreBottom = minOf(coreTop + coreSize, height.toLong())
        PanelixOcrTile(
            top = maxOf(0L, coreTop - margin).toInt(),
            bottom = minOf(height.toLong(), coreBottom + margin).toInt(),
            coreTop = coreTop.toInt(),
            coreBottom = coreBottom.toInt(),
            sample = sample,
        )
    }
}
