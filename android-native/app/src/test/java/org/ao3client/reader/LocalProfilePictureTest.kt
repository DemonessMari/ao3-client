package org.ao3client.reader

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.cancel
import androidx.lifecycle.viewModelScope
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LocalProfilePictureTest {
 @get:Rule val compose=createEmptyComposeRule()
 private fun bytes():ByteArray {val image=Bitmap.createBitmap(400,200,Bitmap.Config.ARGB_8888);image.eraseColor(android.graphics.Color.GREEN);return ByteArrayOutputStream().also{image.compress(Bitmap.CompressFormat.PNG,100,it);image.recycle()}.toByteArray()}
 @Test fun picturesPersistPerAccountAndInvalidImportsPreserveThem(){
  val root=File(RuntimeEnvironment.getApplication().cacheDir,"local-picture-test");root.deleteRecursively();val store=LocalProfilePictures(root)
  store.save("Writer",bytes());assertNotNull(LocalProfilePictures(root).load("writer"));assertNull(store.load("Other"));assertTrue(store.load("Writer")!!.width<=256)
  assertTrue(runCatching{store.save("Writer",byteArrayOf(1,2,3))}.isFailure);assertNotNull(LocalProfilePictures(root).load("Writer"));store.remove("writer");assertNull(store.load("Writer"));root.deleteRecursively()
 }
 @Test fun ownPictureWorksOfflineWithoutRequestsAndDoesNotReplaceOtherProfiles(){
  val app=RuntimeEnvironment.getApplication();val vm=ClientState(app,false,{Archive(it,connectionFactory={error("Local picture must not request AO3")})});vm.username="Writer";vm.localProfilePictures.save("Writer",bytes())
  val controller=Robolectric.buildActivity(ComponentActivity::class.java)
  try{compose.runOnUiThread{controller.setup().visible().get().setContent{MaterialTheme{ProfilePicture(vm,"Writer",size=36.dp)}}};compose.waitForIdle();compose.onNodeWithContentDescription("Local profile picture for Writer").assertExists();compose.onNodeWithText("W").assertDoesNotExist();assertNull(vm.localProfilePictures.load("Other"));vm.removeLocalProfilePicture();assertNull(vm.localProfilePictures.load("Writer"))}
  finally{compose.runOnUiThread{controller.pause().stop().destroy()};vm.viewModelScope.cancel()}
 }
}
