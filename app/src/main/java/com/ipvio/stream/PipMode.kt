package com.ipvio.stream

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.media3.common.Player

/** Mini player: the system's picture-in-picture window when the viewer presses Home while something plays. */
object PipMode {
    /** True while the activity is shown in the small window: the player draws only the picture then. */
    var active by mutableStateOf(false)

    /** Set by the open player screen, null when no player is open. */
    var player: Player? = null

    /** Set by the player screen: false while a second stream is shown. */
    var allowed = true

    private const val ACTION = "com.ipvio.stream.PIP_TOGGLE"

    /** Called from the Home key hook. True when the window was opened. */
    fun enter(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        if (!activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return false
        val p = player ?: return false
        if (!allowed || !p.playWhenReady || p.playerError != null) return false
        if (p.playbackState != Player.STATE_READY && p.playbackState != Player.STATE_BUFFERING) return false
        // False or an exception when the viewer switched picture-in-picture off for the app
        return runCatching { activity.enterPictureInPictureMode(params(activity, p)) }.getOrDefault(false)
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun params(context: Context, p: Player): PictureInPictureParams {
        val size = p.videoSize
        // Android accepts ratios between 1:2.39 and 2.39:1 only
        val ratio = if (size.width > 0 && size.height > 0)
            (size.width * size.pixelWidthHeightRatio / size.height).coerceIn(0.42f, 2.39f) else 16f / 9f
        val playing = p.playWhenReady
        val label = if (playing) "Pause" else "Play"
        val icon = if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(ACTION).setPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE
        )
        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational((ratio * 1000).toInt(), 1000))
            .setActions(listOf(RemoteAction(Icon.createWithResource(context, icon), label, label, intent)))
            .build()
    }

    /** Play / pause button of the small window, only while the window is shown. */
    @Composable
    fun Controls(p: Player) {
        val context = LocalContext.current
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !active) return
        DisposableEffect(p) {
            val activity = findActivity(context)
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, i: Intent?) {
                    if (p.playWhenReady) p.pause() else p.play()
                }
            }
            ContextCompat.registerReceiver(context, receiver, IntentFilter(ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
            val listener = object : Player.Listener {
                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    runCatching { activity?.setPictureInPictureParams(params(context, p)) }
                }
            }
            p.addListener(listener)
            onDispose {
                p.removeListener(listener)
                runCatching { context.unregisterReceiver(receiver) }
            }
        }
    }
}
