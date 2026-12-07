package eu.kanade.presentation.reader

/** A recognized region in normalized coordinates of the unchanged original image. */
internal data class PanelixOcrRegion(
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double,
) {
    init {
        require(left.isFinite() && top.isFinite() && right.isFinite() && bottom.isFinite())
        require(left >= 0.0 && top >= 0.0 && right <= 1.0 && bottom <= 1.0)
        require(left < right && top < bottom)
    }
}

/** Map a tile-local OCR box to the original page. Discard boxes owned by adjacent tiles. */
internal fun panelixOcrRegion(
    tile: PanelixOcrTile,
    imageWidth: Int,
    imageHeight: Int,
    decodedWidth: Int,
    decodedHeight: Int,
    left: Int,
    top: Int,
    right: Int,
    bottom: Int,
): PanelixOcrRegion? {
    require(imageWidth > 0 && imageHeight > 0 && decodedWidth > 0 && decodedHeight > 0)
    require(tile.top >= 0 && tile.bottom <= imageHeight && tile.top < tile.bottom)
    require(tile.coreTop >= tile.top && tile.coreBottom <= tile.bottom && tile.coreTop < tile.coreBottom)
    val x1 = left.coerceIn(0, decodedWidth).toDouble() / decodedWidth
    val x2 = right.coerceIn(0, decodedWidth).toDouble() / decodedWidth
    val y1 = tile.top + top.coerceIn(0, decodedHeight).toDouble() / decodedHeight * (tile.bottom - tile.top)
    val y2 = tile.top + bottom.coerceIn(0, decodedHeight).toDouble() / decodedHeight * (tile.bottom - tile.top)
    if (x1 >= x2 || y1 >= y2 || !tile.owns((y1 + y2) / 2)) return null
    return PanelixOcrRegion(x1, y1 / imageHeight, x2, y2 / imageHeight)
}
