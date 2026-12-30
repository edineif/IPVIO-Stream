package com.ipvio.stream

import android.app.Activity
import androidx.media3.common.Player
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.annotation.RequiresApi
import android.graphics.drawable.Icon
import android.content.IntentFilter
import android.content.Intent
import android.content.BroadcastReceiver
import android.app.RemoteAction
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** T-706 (#617): Android's picture-in-picture for the full player. */
object Pip {
    /** The app is in the small window: the player shows the picture only. */
    var active by mutableStateOf(false)
    /** Set by the full player while it is on screen. */
    @Volatile var candidate: (() -> PipLogic.Candidate?)? = null

    fun supported(c: Context): Boolean =
        Build.VERSION.SDK_INT >= 26 && c.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    /** True when the app now goes into the small window. */
    fun enter(a: Activity): Boolean {
        val c = candidate?.invoke()
        if (Build.VERSION.SDK_INT < 26 || !PipLogic.mayEnter(supported(a), c) || c == null) return false
        val (w, h) = PipLogic.aspect(c.width, c.height)
        return runCatching { a.enterPictureInPictureMode(params(a, w, h, true)) }.getOrDefault(false)
    }

    private const val ACTION = "com.ipvio.stream.PIP_TOGGLE"

    @RequiresApi(Build.VERSION_CODES.O)
    private fun params(c: Context, w: Int, h: Int, playing: Boolean): PictureInPictureParams {
        val label = if (playing) "Pause" else "Play"
        val icon = if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val intent = PendingIntent.getBroadcast(c, 0, Intent(ACTION).setPackage(c.packageName), PendingIntent.FLAG_IMMUTABLE)
        return PictureInPictureParams.Builder().setAspectRatio(Rational(w, h))
            .setActions(listOf(RemoteAction(Icon.createWithResource(c, icon), label, label, intent))).build()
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
                    val (w, h) = PipLogic.aspect(p.videoSize.width, p.videoSize.height)
                    runCatching { activity?.setPictureInPictureParams(params(context, w, h, playWhenReady)) }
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
