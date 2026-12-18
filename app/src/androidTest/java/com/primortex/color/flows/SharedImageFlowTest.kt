package com.primortex.color.flows

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.primortex.color.MainActivity
import com.primortex.color.R
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * An image that another app shares opens the photo picker with it, both when the share comes
 * to the open activity (`onNewIntent`) and when it starts a new one. The second crashed before
 * TEST-072: the app opened the picker before the navigation graph was set.
 */
@RunWith(AndroidJUnit4::class)
class SharedImageFlowTest : FlowTestBase() {
    private var image: Uri? = null

    @After
    fun removeTheImage() {
        image?.let { targetContext.contentResolver.delete(it, null, null) }
    }

    @Test
    fun aSharedImage_opensThePhotoPicker_andItsColorCanBePicked() {
        image = insertSolidImage(Color.rgb(0x33, 0x66, 0xCC))
        val share = Intent(targetContext, MainActivity::class.java)
            .setAction(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, image)
        deliverToOpenActivity(share)

        pickTheColorOfTheImage()
    }

    @Test
    fun aShareThatStartsANewActivity_opensThePhotoPicker_too() {
        image = insertSolidImage(Color.rgb(0x33, 0x66, 0xCC))
        val share = Intent(targetContext, MainActivity::class.java)
            .setAction(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, image)

        // As a gallery app's share: a new activity with the share as its starting intent.
        ActivityScenario.launch<MainActivity>(share).use {
            pickTheColorOfTheImage()
        }
    }

    private fun pickTheColorOfTheImage() {
        waitForText(string(R.string.photo_picking))
        // The image loads in the background, so a tap can come too early: tap again every second.
        val picked = (1..15).any {
            composeRule.onRoot().performTouchInput { click(center) }
            runCatching { composeRule.waitUntil(1_000) { countTexts("‎#3366CC") > 0 } }.isSuccess
        }
        assertTrue("the color of the shared image was not picked", picked)
    }

    /** A plain one-color PNG in the shared pictures, as a gallery app would share it. */
    private fun insertSolidImage(color: Int): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "shared-image-test.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        }
        val resolver = targetContext.contentResolver
        // A run that was stopped can leave its image behind.
        resolver.delete(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            "${MediaStore.Images.Media.DISPLAY_NAME} = ?",
            arrayOf("shared-image-test.png")
        )
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)!!
        val bitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        resolver.openOutputStream(uri)!!.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return uri
    }
}
