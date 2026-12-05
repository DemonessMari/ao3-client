package org.ao3client.reader

import android.view.View
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE,qualifiers="w360dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewScreenRenderingTest{
 @get:Rule val compose=createEmptyComposeRule()
 private fun capture(view:View,name:String){view.measure(View.MeasureSpec.makeMeasureSpec(360,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.EXACTLY));view.layout(0,0,360,800);System.getenv("AO3_NEW_UI_EVIDENCE")?.let{path->val file=java.io.File(path,"$name.png");file.parentFile.mkdirs();val bitmap=Bitmap.createBitmap(360,800,Bitmap.Config.ARGB_8888);view.draw(Canvas(bitmap));file.outputStream().use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)};bitmap.recycle()}}
 @Test fun writingUsesItsOwnEditorAndLocalDraftCanBeReopened(){
  val app=RuntimeEnvironment.getApplication();val vm=ClientState(app,false);vm.newWriting("Local chapter","<p>Some text</p>")
  val controller=Robolectric.buildActivity(ComponentActivity::class.java)
  compose.runOnUiThread{controller.get().setTheme(android.R.style.Theme_Material_Light_NoActionBar);controller.setup().visible().get().setContent{MaterialTheme{ClientApp(vm)}}}
  try{compose.waitForIdle();compose.runOnUiThread{capture(controller.get().window.decorView,"writing")};compose.onNodeWithText("File").assertExists().performClick();compose.onNodeWithText("Summary").performClick();compose.onNodeWithText("Summary").assertExists();compose.onNodeWithText("Drafts").performClick();compose.waitUntil(5000){vm.writingDrafts.any{it.fields["work[title]"]==listOf("Local chapter")}};compose.onNodeWithText("Local chapter").assertExists().performClick();compose.onNodeWithText("File").assertExists();assertEquals("<p>Some text</p>",vm.writingBody)}
  finally{compose.runOnUiThread{controller.pause().stop().destroy()};vm.discardAllDrafts();vm.viewModelScope.cancel()}
 }
 @Test fun mailSetupDisplaysAllRequiredFieldsWithoutOpeningAConnection(){
  val model=MailInboxModel(RuntimeEnvironment.getApplication());val controller=Robolectric.buildActivity(ComponentActivity::class.java)
  compose.runOnUiThread{controller.get().setTheme(android.R.style.Theme_Material_Light_NoActionBar);controller.setup().visible().get().setContent{MaterialTheme{MailInboxScreen(model)}}}
  try{compose.waitForIdle();compose.runOnUiThread{capture(controller.get().window.decorView,"mail")};compose.onNodeWithText("IMAP host").assertExists();compose.onNodeWithText("Password (not saved)").assertExists();compose.onNodeWithText("Open inbox").assertExists();assertFalse(model.loading);assertTrue(model.entries.isEmpty())}
  finally{compose.runOnUiThread{controller.pause().stop().destroy()};model.disconnect();model.viewModelScope.cancel()}
 }
 @Test fun newsKeepsHeadingsAndParagraphsAndShowsFeedControls(){
  val app=RuntimeEnvironment.getApplication();val page=javaClass.classLoader!!.getResource("news-index.html")!!.readText()
  val vm=ClientState(app,false,{prefs->Archive(prefs,connectionFactory={url->object:java.net.HttpURLConnection(url){override fun connect(){};override fun disconnect(){};override fun usingProxy()=false;override fun getResponseCode()=200;override fun getInputStream():java.io.InputStream=page.byteInputStream();override fun getHeaderFields():Map<String,List<String>> = emptyMap()}})})
  vm.navigate("news");val controller=Robolectric.buildActivity(ComponentActivity::class.java)
  compose.runOnUiThread{controller.get().setTheme(android.R.style.Theme_Material_Light_NoActionBar);controller.setup().visible().get().setContent{MaterialTheme{ClientApp(vm)}}}
  try{compose.waitForIdle();compose.waitUntil(5000){org.robolectric.shadows.ShadowLooper.idleMainLooper();vm.newsPage!=null || vm.error!=null};assertNull(vm.error);compose.waitForIdle();compose.runOnUiThread{capture(controller.get().window.decorView,"news")};compose.onNodeWithText("Story heading").assertExists();compose.onNodeWithText("First paragraph",substring=true).assertExists();compose.onNodeWithText("Second story").assertExists();compose.onNodeWithText("Next").performScrollTo().performClick();compose.waitUntil(5000){org.robolectric.shadows.ShadowLooper.idleMainLooper();vm.newsPage?.source=="/admin_posts?page=2"};compose.waitForIdle();compose.onNodeWithText("Story heading").assertIsDisplayed();compose.onNodeWithText("Following").performClick();compose.onNodeWithText("AO3 tag feed URL").assertExists();compose.runOnUiThread{capture(controller.get().window.decorView,"following")}}
  finally{compose.runOnUiThread{controller.pause().stop().destroy()};vm.viewModelScope.cancel()}
 }
}
