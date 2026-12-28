package ru.piluli.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Render the actual unmasked launcher artwork for the local store listing. */
class StoreIconTest {
    @Test fun exportStoreIcon() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assumeTrue(context.packageName.startsWith("ru.piluli.app.qa"))
        assumeTrue(InstrumentationRegistry.getArguments().getString("exportIcon") == "true")
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val background = checkNotNull(context.getDrawable(R.drawable.ic_launcher_background))
        background.setBounds(-128, -128, 640, 640)
        background.draw(canvas)
        val icon = checkNotNull(context.getDrawable(R.drawable.ic_launcher_foreground))
        icon.setBounds(-128, -128, 640, 640)
        icon.draw(canvas)
        context.cacheDir.resolve("store-icon.png").outputStream().use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
