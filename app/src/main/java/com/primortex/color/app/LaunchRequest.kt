package com.primortex.color.app

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

/** A screen that another app or a launcher shortcut asked the app to open. */
sealed interface LaunchRequest {
    /** An image that another app shared; opens the photo picker with it. */
    data class Photo(val uri: String) : LaunchRequest
    data object LiveCamera : LaunchRequest
    data object SavedColors : LaunchRequest
    data object ColorSlider : LaunchRequest

    companion object {
        // The shortcut actions are also written in res/xml/shortcuts.xml.
        private const val ACTION_LIVE_CAMERA = "com.primortex.color.action.LIVE_CAMERA"
        private const val ACTION_SAVED_COLORS = "com.primortex.color.action.SAVED_COLORS"
        private const val ACTION_COLOR_SLIDER = "com.primortex.color.action.COLOR_SLIDER"

        fun from(intent: Intent?): LaunchRequest? = when (intent?.action) {
            Intent.ACTION_SEND ->
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?.takeIf { intent.type?.startsWith("image/") == true }
                    // Only an image on the device. Another app must not make this app load an
                    // address on the internet. The store screenshot script shares a file path.
                    ?.takeIf { it.scheme == "content" || it.scheme == "file" }
                    ?.let { Photo(it.toString()) }

            ACTION_LIVE_CAMERA -> LiveCamera
            ACTION_SAVED_COLORS -> SavedColors
            ACTION_COLOR_SLIDER -> ColorSlider
            else -> null
        }
    }
}
