@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package org.ao3client.reader

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE,qualifiers="w320dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StorageControlsTest {
 @get:Rule val compose=createEmptyComposeRule()
 private val fic=Fic("987654","Saved fixture","Writer")
 private fun model():ClientState {val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("native-reader",0).edit().clear().commit();File(app.filesDir,"reading-library").deleteRecursively();File(app.filesDir,"drafts").deleteRecursively();val library=ReadingLibrary(File(app.filesDir,"reading-library"));library.saveOffline(fic,listOf(Chapter("One","Original text")));library.favorite(fic.id,true);library.addBookmark(fic.id,"Here",0,0,0);return ClientState(app,false,{prefs->Archive(prefs,connectionFactory={error("These controls must not contact AO3")})})}
 private fun arrange(activity:ComponentActivity){val root=activity.window.decorView;root.measure(View.MeasureSpec.makeMeasureSpec(320,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.EXACTLY));root.layout(0,0,320,800)}
 @Test fun storageDeletesOnlyConfirmedDataAndKeepsReadingState(){
  val vm=model();vm.username="Writer";val root=File(RuntimeEnvironment.getApplication().filesDir,"drafts");val drafts=LocalDrafts(root);for(owner in listOf("Writer","Other"))drafts.save(LocalDraft(owner,"comment|7",mapOf("comment[content]" to listOf(owner))))
  val controller=Robolectric.buildActivity(ComponentActivity::class.java)
  try{
   compose.runOnUiThread{controller.get().setTheme(android.R.style.Theme_Material_Light_NoActionBar);controller.setup().visible().get().setContent{MaterialTheme{Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){StorageControls(vm)}}}}
   compose.waitForIdle();compose.runOnUiThread{arrange(controller.get())};compose.waitForIdle()
   System.getenv("AO3_STORAGE_RENDER")?.let{path->compose.runOnUiThread{val bitmap=Bitmap.createBitmap(320,800,Bitmap.Config.ARGB_8888);controller.get().window.decorView.draw(Canvas(bitmap));File(path).outputStream().use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}}
   compose.onNodeWithText("Discard local drafts").performScrollTo().performClick();compose.onNodeWithText("Cancel").performClick();assertNotNull(drafts.load("Writer","comment|7"))
   compose.onNodeWithText("Discard local drafts").performClick();compose.onNodeWithText("Remove").performClick();assertNull(drafts.load("Writer","comment|7"));assertNotNull(drafts.load("Other","comment|7"))
   compose.onNodeWithText("Remove all offline copies").performScrollTo().performClick();compose.onNodeWithText("Remove").performClick();compose.waitUntil(5000){org.robolectric.shadows.ShadowLooper.idleMainLooper();!vm.loading}
   val library=ReadingLibrary(File(RuntimeEnvironment.getApplication().filesDir,"reading-library"));val entry=library.entries().single{it.fic.id==fic.id};assertFalse(entry.offline);assertTrue(entry.favorite);assertEquals("Here",library.bookmarks(fic.id).single().title)
  }finally{compose.runOnUiThread{controller.pause().stop().destroy()};vm.viewModelScope.cancel()}
 }
 @Test fun requestStatusWaitsForSlowRequestsAndKeepsCancelAccessible(){
  val loading=mutableStateOf(true);var canceled=0;val controller=Robolectric.buildActivity(ComponentActivity::class.java);compose.mainClock.autoAdvance=false
  try{
   compose.runOnUiThread{controller.get().setTheme(android.R.style.Theme_Material_Light_NoActionBar);controller.setup().visible().get().setContent{MaterialTheme{RequestStatus(loading.value,{canceled++})}}}
   compose.waitForIdle();compose.onNodeWithContentDescription("Cancel request").assertDoesNotExist()
   compose.mainClock.advanceTimeBy(600);compose.waitForIdle();compose.runOnUiThread{arrange(controller.get())};compose.waitForIdle()
   compose.onNodeWithContentDescription("Cancel request").assertIsDisplayed().performClick();assertEquals(1,canceled)
   System.getenv("AO3_REQUEST_RENDER")?.let{path->compose.runOnUiThread{val bitmap=Bitmap.createBitmap(320,800,Bitmap.Config.ARGB_8888);controller.get().window.decorView.draw(Canvas(bitmap));File(path).outputStream().use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}}
   compose.runOnUiThread{loading.value=false};compose.mainClock.advanceTimeByFrame();compose.waitForIdle();compose.onNodeWithContentDescription("Cancel request").assertDoesNotExist()
  }finally{compose.mainClock.autoAdvance=true;compose.runOnUiThread{controller.pause().stop().destroy()}}
 }
 @Test fun favoriteIconHasAnAccessibleCheckedStateAndDoesNotOpenTheWork(){
  val vm=model();val controller=Robolectric.buildActivity(ComponentActivity::class.java)
  try{
   compose.runOnUiThread{controller.get().setTheme(android.R.style.Theme_Material_Light_NoActionBar);controller.setup().visible().get().setContent{MaterialTheme{LibraryScreen(vm)}}}
   compose.waitForIdle();compose.runOnUiThread{arrange(controller.get())};compose.waitForIdle()
   compose.onNodeWithContentDescription("Remove local favorite").assertIsOn().performClick();compose.onNodeWithContentDescription("Add local favorite").assertIsOff();assertFalse(vm.libraryEntries.single{it.fic.id==fic.id}.favorite);assertNull(vm.error);assertNull(vm.selected);assertEquals("home",vm.screen)
   compose.onNodeWithContentDescription("Add local favorite").performClick();compose.onNodeWithContentDescription("Remove local favorite").assertIsOn();assertTrue(vm.libraryEntries.single{it.fic.id==fic.id}.favorite)
  }finally{compose.runOnUiThread{controller.pause().stop().destroy()};vm.viewModelScope.cancel()}
 }
}
