package com.ipvio.stream

import java.net.URLEncoder

/**
 * T-481: addresses of the help website (GitHub Pages, branch `gh-pages`) for the QR codes in the app.
 * A link carries only a topic, an error code from the fixed list [CODES], the app language, the app version and the device
 * model. Playlist addresses, logins and channel names never go in: error texts are only compared, never copied.
 * The page `go/` of the website reads the parameters; its topics and codes must stay the same for older app versions.
 * Without Android, testable.
 */
object HelpLinkLogic {
    const val SITE = ""
    /** Short form for people who type the address. */
    const val SITE_SHORT = ""

    const val TOPIC_PLAYLIST = "playlist-not-loading"
    const val TOPIC_ADD = "add-playlist"
    const val TOPIC_PHONE = "phone-page"
    const val TOPIC_PLAYER = "channel-not-playing"
    const val TOPIC_BACKUP = "backup-transfer"

    /** Every error code a link may carry, apart from the HTTP status numbers 400 to 599. */
    val CODES = setOf("timeout", "dns", "refused", "tls", "memory", "storage", "empty", "portal", "format", "geo")

    /** Where a help button leads: a page of the website and the error to open there ("" = none). */
    data class Target(val topic: String, val code: String = "")

    /** The overview with all guides. */
    val ALL = Target("")

    private const val MAX_DEVICE = 24

    fun url(target: Target, lang: String, version: String, device: String): String {
        val p = ArrayList<String>()
        if (target.topic.isNotEmpty()) p += "t=" + target.topic
        if (allowed(target.code)) p += "e=" + target.code
        p += "l=" + lang
        val v = version.filter { it.isLetterOrDigit() || it == '.' || it == '-' }.take(16)
        if (v.isNotEmpty()) p += "v=$v"
        val d = device.trim().take(MAX_DEVICE).trim()
        if (d.isNotEmpty()) p += "d=" + URLEncoder.encode(d, "UTF-8")
        return SITE + "go/?" + p.joinToString("&")
    }

    private fun allowed(code: String): Boolean = code in CODES || code.toIntOrNull() in 400..599

    /** A status as the playlist texts write it, "(403)" or "Fehler 403"; a line number such as "File.kt:512" is none. */
    private val STATUS = Regex("""(?:\(|Fehler )([45]\d\d)\b""")

    /**
     * Help for an error text of the playlist screens ([PlaylistStore.error], German source text); null = nothing to help with
     * (no error, or the user cancelled).
     */
    fun forPlaylist(error: String?): Target? = null

    private val FORMAT_ERRORS = setOf(
        PlaybackErrorCodes.DECODER_INIT_FAILED, PlaybackErrorCodes.DECODING_FAILED, PlaybackErrorCodes.DECODING_FORMAT_UNSUPPORTED,
        PlaybackErrorCodes.PARSING_CONTAINER_MALFORMED, PlaybackErrorCodes.PARSING_MANIFEST_MALFORMED, PlaybackErrorCodes.PARSING_CONTAINER_UNSUPPORTED
    )

    /** Error code for a failed playback; the branches follow [playbackErrorText]. */
    fun playerCode(code: Int, status: Int, tls: Boolean, thirdParty: Boolean): String = when {
        tls -> "tls"
        status == 403 && thirdParty -> "geo"
        status in 400..599 -> status.toString()
        code == PlaybackErrorCodes.IO_NETWORK_CONNECTION_FAILED || code == PlaybackErrorCodes.IO_NETWORK_CONNECTION_TIMEOUT -> "timeout"
        code in FORMAT_ERRORS -> "format"
        else -> ""
    }

    /**
     * Help for the message box of the player. [failed] is the final error (message and code) of the current title; the box also shows
     * "retrying" messages, which get no help. Null = no QR code.
     */
    fun forPlayer(message: String, failed: Pair<String, String>?): Target? = null
}
