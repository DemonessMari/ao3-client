package org.ao3client.reader

import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ContentImageTest {
 @Test fun savedImageLoadsOfflineAndKeepsItsPixels()=runBlocking {
  val original=Bitmap.createBitmap(32,16,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.RED)}
  val bytes=ByteArrayOutputStream().also{assertTrue(original.compress(Bitmap.CompressFormat.PNG,100,it))}.toByteArray()
  val source="data:image/png;base64,"+java.util.Base64.getEncoder().encodeToString(bytes)
  val decoded=loadContentImage(source,false)!!
  assertEquals(32,decoded.width);assertEquals(16,decoded.height);assertEquals(Color.RED,decoded.getPixel(10,8))
  assertNull(loadContentImage("https://example.com/image.png",false))
 }
 @Test fun nonImagesAreRejectedBeforeDecode(){assertThrows(IllegalArgumentException::class.java){decodePageImage("<html>Not an image</html>".toByteArray())}}
 @Test fun nativeVisionAdjustmentsPreserveAlphaAndApplyToPixels(){
  val source=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888).apply{setPixel(0,0,Color.argb(255,255,0,0))}
  assertSame(source,adjustedContentImage(source,ReaderAccessibility()))
  assertEquals(Color.CYAN,adjustedContentImage(source,ReaderAccessibility(colors="invert")).getPixel(0,0))
  val gray=adjustedContentImage(source,ReaderAccessibility(colors="gray")).getPixel(0,0);assertEquals(Color.red(gray),Color.green(gray));assertEquals(Color.green(gray),Color.blue(gray))
  val assisted=adjustedContentImage(source,ReaderAccessibility(colors="deuteranopia")).getPixel(0,0);assertNotEquals(Color.RED,assisted);assertEquals(255,Color.alpha(assisted))
 }
}
