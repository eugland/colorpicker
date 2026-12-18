package com.primortex.color.app

import android.content.Intent
import android.net.Uri
import com.primortex.color.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class LaunchRequestUnitTest {
    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
    }

    private fun share(uri: String, type: String = "image/jpeg") =
        Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))

    @Test
    fun sharedImageOnTheDevice_opensThePhotoPicker() {
        val uri = "content://media/external/images/media/7"
        assertEquals(LaunchRequest.Photo(uri), LaunchRequest.from(share(uri)))
    }

    @Test
    fun sharedInternetAddress_isRefused() {
        assertNull(LaunchRequest.from(share("https://example.com/a.jpg")))
        assertNull(LaunchRequest.from(share("http://example.com/a.jpg")))
        assertNull(LaunchRequest.from(share("HTTPS://example.com/a.jpg")))
        assertNull(LaunchRequest.from(share("ftp://example.com/a.jpg")))
        assertNull(LaunchRequest.from(share("javascript:alert(1)")))
    }

    @Test
    fun sharedFileThatIsNotAnImage_isRefused() {
        assertNull(LaunchRequest.from(share("content://media/external/file/7", type = "text/plain")))
    }

    @Test
    fun sharedImageFile_opensThePhotoPicker() {
        // The store screenshot script shares a file path.
        val uri = "file:///sdcard/Pictures/shot.png"
        assertEquals(LaunchRequest.Photo(uri), LaunchRequest.from(share(uri, type = "image/png")))
    }

    @Test
    fun aShareWithoutAnImageOrAType_isRefused() {
        assertNull(LaunchRequest.from(Intent(Intent.ACTION_SEND).setType("image/jpeg")))
        assertNull(
            LaunchRequest.from(
                Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, Uri.parse("content://media/external/images/media/7"))
            )
        )
    }

    @Test
    fun aNormalStart_opensNoScreen() {
        assertNull(LaunchRequest.from(null))
        assertNull(LaunchRequest.from(Intent(Intent.ACTION_MAIN)))
        assertNull(LaunchRequest.from(Intent()))
    }

    @Test
    fun everyLauncherShortcut_opensItsScreen() {
        val app = RuntimeEnvironment.getApplication()
        val actions = mutableListOf<String>()
        val labels = mutableListOf<String>()
        app.resources.getXml(R.xml.shortcuts).use { parser ->
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType != XmlPullParser.START_TAG) continue
                when (parser.name) {
                    "intent" -> actions += parser.getAttributeValue(ANDROID, "action")
                    "shortcut" -> labels += app.getString(parser.getAttributeResourceValue(ANDROID, "shortcutShortLabel", 0))
                }
            }
        }

        assertEquals(3, labels.count { it.isNotBlank() })

        assertEquals(
            listOf(LaunchRequest.LiveCamera, LaunchRequest.SavedColors, LaunchRequest.ColorSlider),
            actions.map { LaunchRequest.from(Intent(it)) }
        )
    }
}
