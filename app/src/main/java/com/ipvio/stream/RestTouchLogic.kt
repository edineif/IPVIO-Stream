package com.ipvio.stream

/**
 * T-224l: the last decisions that differ on a phone or tablet (touch) from the TV: archive page, simple mode overlay, downloads,
 * update dialog, donation links, layout editors. Pure, no Android imports, so a JVM test covers them. On TV every function returns
 * today's behaviour.
 */
object RestTouchLogic {
    /** M22: a tap on an archive channel selects it (its shows appear); on TV the shown channel follows the focus. */
    fun archiveTapSelects(touch: Boolean): Boolean = touch

    /** M22: a long press on a show of the archive page shows its description (there is no focus on touch). */
    fun archiveHoldShowsInfo(touch: Boolean): Boolean = touch

    /** B2: the PIN overlay of simple mode takes the taps next to the pad, so they do not reach the tiles below. */
    fun boomerOverlayTakesTaps(touch: Boolean): Boolean = touch

    /** B4: Back closes an opened series in Downloads first. On touch only (TV keeps today's Back). */
    fun downloadsBackClosesSeries(touch: Boolean, seriesOpen: Boolean): Boolean = touch && seriesOpen

    /** P9: the release notes of the update dialog scroll on touch, with the buttons fixed below. */
    fun updateNotesScroll(touch: Boolean): Boolean = touch

    /** P10: the hint "Up / Down scrolls" of the What's new dialog names keys; it is hidden on touch (a swipe scrolls). */
    fun whatsNewKeyHintShown(touch: Boolean): Boolean = !touch

    /** P15: height in dp of the diagnostics report box: 380 on TV (unchanged), 300 on touch so it fits a phone screen. */
    fun logBoxHeightDp(touch: Boolean): Int = if (touch) 300 else 380

}
