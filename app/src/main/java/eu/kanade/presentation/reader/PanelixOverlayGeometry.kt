package eu.kanade.presentation.reader

/** Convert page-normalized bounds to a complete, visible tile-local rectangle. */
internal fun panelixOverlayBounds(
    region: PanelixOcrRegion,
    tile: PanelixOcrTile,
    imageHeight: Int,
): PanelixOcrRegion? {
    require(imageHeight > 0 && tile.top >= 0 && tile.bottom <= imageHeight && tile.top < tile.bottom)
    val start = tile.top.toDouble() / imageHeight
    val end = tile.bottom.toDouble() / imageHeight
    // Do not display a partial translation box at a tile seam.
    if (region.top < start || region.bottom > end) return null
    val span = end - start
    return PanelixOcrRegion(
        region.left,
        ((region.top - start) / span).coerceIn(0.0, 1.0),
        region.right,
        ((region.bottom - start) / span).coerceIn(0.0, 1.0),
    )
}
