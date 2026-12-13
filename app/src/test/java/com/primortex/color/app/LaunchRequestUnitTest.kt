package com.primortex.color.app

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
class LaunchRequestUnitTest {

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
    }

    @Test
    fun sharedFileThatIsNotAnImage_isRefused() {
        assertNull(LaunchRequest.from(share("content://media/external/file/7", type = "text/plain")))
    }
}
