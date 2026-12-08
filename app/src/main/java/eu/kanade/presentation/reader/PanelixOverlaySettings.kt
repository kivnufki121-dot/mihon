package eu.kanade.presentation.reader

internal data class PanelixOverlaySettings(
    val fontMultiplier: Float = 1f,
    val backgroundOpacity: Float = 1f,
) {
    init {
        require(fontMultiplier.isFinite() && fontMultiplier in 0.75f..1.5f)
        require(backgroundOpacity.isFinite() && backgroundOpacity in 0.6f..1f)
    }

    fun fontSizeSp(regionHeightDp: Float): Float {
        require(regionHeightDp.isFinite() && regionHeightDp > 0f)
        return (regionHeightDp / 2f * fontMultiplier).coerceIn(8f, 20f)
    }
}
