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
 @Test fun webpIsAcceptedAndCropCoordinatesStayInsideTheImage(){
  val image=Bitmap.createBitmap(800,400,Bitmap.Config.ARGB_8888);val data=ByteArrayOutputStream().also{image.compress(Bitmap.CompressFormat.WEBP,90,it)}.toByteArray();val decoded=prepareLocalPicture(data);assertEquals(800,decoded.width);val crop=pictureCrop(decoded,2f,1f,0f);assertEquals(android.graphics.Rect(600,0,800,200),crop);image.recycle();decoded.recycle()
 }
 @Test fun picturesPersistPerAccountAndInvalidImportsPreserveThem(){
  val root=File(RuntimeEnvironment.getApplication().cacheDir,"local-picture-test");root.deleteRecursively();val store=LocalProfilePictures(root)
  store.save("Writer",bytes());assertNotNull(LocalProfilePictures(root).load("writer"));assertNull(store.load("Other"));assertTrue(store.load("Writer")!!.width<=256)
  assertTrue(runCatching{store.save("Writer",byteArrayOf(1,2,3))}.isFailure);assertNotNull(LocalProfilePictures(root).load("Writer"));store.remove("writer");assertNull(store.load("Writer"));root.deleteRecursively()
 }
 @Test fun cropPreviewCanCancelWithoutReplacingThePictureThenSaveASquare(){
  val app=RuntimeEnvironment.getApplication();val vm=ClientState(app,false,{Archive(it,connectionFactory={error("Crop must stay local")})});vm.username="CropWriter";vm.localProfilePictures.save("CropWriter",bytes());val original=vm.localProfilePictures.load("CropWriter")!!
  val input=File(app.cacheDir,"crop-input.png");input.writeBytes(bytes());val controller=Robolectric.buildActivity(ComponentActivity::class.java)
  try{compose.runOnUiThread{controller.setup().visible().get().setContent{MaterialTheme{LocalPictureCrop(vm)}};vm.importLocalProfilePicture(app.contentResolver,android.net.Uri.fromFile(input))};compose.waitUntil(10000){org.robolectric.shadows.ShadowLooper.idleMainLooper();!vm.localPictureImporting};assertNull(vm.error);assertNotNull(vm.localPictureDraft);compose.onNodeWithContentDescription("Profile picture crop preview").assertExists();compose.onNodeWithText("Cancel").performClick();compose.waitForIdle();assertNull(vm.localPictureDraft);assertSame(original,vm.localProfilePictures.load("CropWriter"))
   compose.runOnUiThread{vm.importLocalProfilePicture(app.contentResolver,android.net.Uri.fromFile(input))};compose.waitUntil(10000){org.robolectric.shadows.ShadowLooper.idleMainLooper();!vm.localPictureImporting};assertNull(vm.error);assertNotNull(vm.localPictureDraft);compose.onNodeWithText("Save").performClick();compose.waitForIdle();assertNull(vm.localPictureDraft);val saved=vm.localProfilePictures.load("CropWriter")!!;assertEquals(saved.width,saved.height)
  }finally{compose.runOnUiThread{controller.pause().stop().destroy()};vm.viewModelScope.cancel();input.delete();vm.localProfilePictures.remove("CropWriter")}
 }
 @Test fun localBookmarkNotesSurviveAFailedOfflineDownload(){
  val vm=ClientState(RuntimeEnvironment.getApplication(),false,{Archive(it,connectionFactory={throw java.io.IOException("Offline")})});val fic=Fic("987000034","Local work","Writer")
  try{compose.runOnUiThread{vm.saveLocalWorkBookmark(fic,"Keep these notes","comfort",true)};compose.waitUntil(10000){org.robolectric.shadows.ShadowLooper.idleMainLooper();!vm.loading};assertNotNull(vm.error);val entry=vm.libraryEntries.single{it.fic.id==fic.id};assertTrue(entry.bookmarked);assertEquals("Keep these notes",entry.localNotes);assertEquals("comfort",entry.localTags);assertFalse(entry.offline)}finally{vm.viewModelScope.cancel()}
 }
 @Test fun ownPictureWorksOfflineWithoutRequestsAndDoesNotReplaceOtherProfiles(){
  val app=RuntimeEnvironment.getApplication();val vm=ClientState(app,false,{Archive(it,connectionFactory={error("Local picture must not request AO3")})});vm.username="Writer";vm.localProfilePictures.save("Writer",bytes())
  val controller=Robolectric.buildActivity(ComponentActivity::class.java)
  try{compose.runOnUiThread{controller.setup().visible().get().setContent{MaterialTheme{ProfilePicture(vm,"Writer",size=36.dp)}}};compose.waitForIdle();compose.onNodeWithContentDescription("Local profile picture for Writer").assertExists();compose.onNodeWithText("W").assertDoesNotExist();assertNull(vm.localProfilePictures.load("Other"));vm.removeLocalProfilePicture();assertNull(vm.localProfilePictures.load("Writer"))}
  finally{compose.runOnUiThread{controller.pause().stop().destroy()};vm.viewModelScope.cancel()}
 }
}
