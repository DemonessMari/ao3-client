@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
package org.ao3client.reader

import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE,qualifiers="w320dp-h800dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiConsistencyTest {
 @get:Rule val compose=createEmptyComposeRule()
 @Before fun resetDisplay(){RuntimeEnvironment.setFontScale(1f)}
 private fun model():ClientState {val app=RuntimeEnvironment.getApplication();app.getSharedPreferences("native-reader",0).edit().clear().commit();File(app.filesDir,"reading-library").deleteRecursively();return ClientState(app,false,{Archive(it,connectionFactory={error("UI checks must not contact AO3")})})}
 private fun render(height:Int=800,readerVm:ClientState?=null,content:@Composable ()->Unit):ActivityController<out ComponentActivity>{
  val controller:ActivityController<out ComponentActivity> = if(readerVm==null)Robolectric.buildActivity(ComponentActivity::class.java) else Robolectric.buildActivity(MainActivity::class.java)
  compose.runOnUiThread{controller.get().setTheme(android.R.style.Theme_Material_Light_NoActionBar);if(readerVm==null)controller.setup().visible() else {controller.create();controller.get().viewModelStore.put("androidx.lifecycle.ViewModelProvider.DefaultKey:"+ClientState::class.java.canonicalName,readerVm);controller.start().resume().visible()};controller.get().setContent{MaterialTheme{content()}}}
  compose.waitForIdle();compose.runOnUiThread{val root=controller.get().window.decorView;root.measure(View.MeasureSpec.makeMeasureSpec(320,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));root.layout(0,0,320,height)};compose.waitForIdle();return controller
 }
 private fun close(controller:ActivityController<out ComponentActivity>,vm:ClientState?=null){compose.runOnUiThread{controller.pause().stop().destroy()};vm?.viewModelScope?.cancel();compose.mainClock.autoAdvance=true}
 @Test fun libraryFavoriteBelongsToTheTitleAndDoesNotOpenTheWork(){
  val vm=model();val fic=Fic("35001","A long work title that wraps on a narrow phone","Writer");ReadingLibrary(File(RuntimeEnvironment.getApplication().filesDir,"reading-library")).saveOffline(fic,listOf(Chapter("One","Text")));vm.refreshLibrary();val controller=render{LibraryScreen(vm)}
  try{
   val heart=compose.onNodeWithContentDescription("Add local favorite");val title=compose.onNodeWithText(fic.title,useUnmergedTree=true).fetchSemanticsNode().boundsInRoot;val bounds=heart.fetchSemanticsNode().boundsInRoot
   assertTrue("Favorite overlaps title: $bounds / $title",bounds.left>=title.right)
   assertTrue("Favorite remains in action row",bounds.top<compose.onNodeWithText("Bookmark work").fetchSemanticsNode().boundsInRoot.top)
   heart.performClick();compose.waitForIdle();assertTrue("Favorite was not saved",vm.libraryEntries.single().favorite);assertNull(vm.selected)
  }finally{close(controller,vm)}
 }
 @Test fun nonTabScreensKeepActionsAboveSystemNavigationWhenIdle(){
  val vm=model();vm.screen="details"
  val controller=render{Scaffold(bottomBar={ClientBottomArea(vm,WindowInsets(0,0,0,48))}){padding->Column(Modifier.fillMaxSize().padding(padding),verticalArrangement=Arrangement.Bottom){SkinButton(onClick={}){Text("Bottom action")}}}}
  try{assertTrue(compose.onNodeWithText("Bottom action").fetchSemanticsNode().boundsInRoot.bottom<=752f)}finally{close(controller,vm)}
 }
 @Test fun paginationAlignsAndDoesNotOverlapAtLargeFontSizes(){
  val page=mutableIntStateOf(1234567);var previous=0;var next=0
  val controller=render{val density=LocalDensity.current;CompositionLocalProvider(LocalDensity provides Density(density.density,1.8f)){PageNavigation(page.intValue,9999999,true,{previous++},{next++})}}
  try{
   val left=compose.onNodeWithContentDescription("Previous page").fetchSemanticsNode().boundsInRoot;val right=compose.onNodeWithContentDescription("Next page").fetchSemanticsNode().boundsInRoot
   val counter=compose.onNodeWithText("1234567 / 9999999").fetchSemanticsNode().boundsInRoot
   assertEquals(left.center.y,counter.center.y,1f);assertEquals(right.center.y,counter.center.y,1f);assertTrue(left.right<=counter.left);assertTrue(counter.right<=right.left)
   val layouts=mutableListOf<TextLayoutResult>();compose.onNodeWithText("1234567 / 9999999").performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(layouts)};assertFalse(layouts.single().didOverflowHeight)
   compose.onNodeWithContentDescription("Next page").performSemanticsAction(SemanticsActions.OnClick){it()};assertEquals(1,next)
   assertEquals(0,previous)
  }finally{close(controller)}
 }
 @Test fun toggleLabelsExposeTheirStateAndCanBeTapped(){
  val checked=mutableStateOf(false);val included=mutableStateOf(false)
  val controller=render{Column{LabeledSwitch("Keep screen on",checked.value,{checked.value=it});LabeledCheckbox("Include text",included.value,{included.value=it})}}
  try{compose.onNodeWithText("Keep screen on").assertIsOff().performClick();compose.onNodeWithText("Keep screen on").assertIsOn();compose.onNodeWithText("Include text").assertIsOff().performClick();compose.onNodeWithText("Include text").assertIsOn()}finally{close(controller)}
 }
 @Test fun disabledChoiceHeadersDoNotLookOrActEnabled(){
  var changes=0;val field=AccountField("work[rating]","Rating","choice",listOf("a"),listOf(Choice("Choice A","a"),Choice("Choice B","b")))
  val controller=render{AccountFieldControl("/works/new",field,listOf("a"),false){changes++}}
  try{compose.onNodeWithText("Rating").assertIsNotEnabled().performTouchInput{click()};compose.onNodeWithText("Choice B").assertDoesNotExist();assertEquals(0,changes)}finally{close(controller)}
 }
 @Test fun decorativeCardImagesHaveTheirOwnSpaceOnEitherSideAndBelowText(){
  compose.mainClock.autoAdvance=false
  val original=AppSkin.parse(javaClass.classLoader!!.getResource("illustrated/nebula.json")!!.readBytes());val skin=mutableStateOf(original)
  val title="A long title that needs several lines on a narrow phone"
  val controller=render{CompositionLocalProvider(LocalAppSkin provides skin.value){MaterialTheme(colorScheme=skin.value.colorScheme()){SkinCard({}){Text(title);Text("by Sample Writer");Text("Available offline")}}}}
  try{for(anchor in listOf("bottom-right","top-left","center")){
   compose.runOnUiThread{skin.value=original.copy(layers=original.layers.map{if(it.target=="cards" && it.placement=="overlay")it.copy(anchor=anchor) else it})};compose.mainClock.advanceTimeBy(500);compose.waitForIdle()
   val art=compose.onNodeWithTag("cardDecoration",useUnmergedTree=true).fetchSemanticsNode().boundsInRoot
   for(label in listOf(title,"by Sample Writer","Available offline")){val text=compose.onNodeWithText(label,useUnmergedTree=true).fetchSemanticsNode().boundsInRoot;assertFalse("$anchor overlaps $label",art.overlaps(text))}
  }}finally{close(controller)}
 }
 @Test fun menuTextHonorsTheButtonTextScale(){
  val skin=AppSkin.preset("light").copy(components=mapOf("buttons" to mapOf("textScale" to 1.4)))
  val controller=render{CompositionLocalProvider(LocalAppSkin provides skin){MenuRow("Report abuse",{})}}
  try{val layouts=mutableListOf<TextLayoutResult>();compose.onNodeWithText("Report abuse",useUnmergedTree=true).performSemanticsAction(SemanticsActions.GetTextLayoutResult){it(layouts)};assertEquals(22.4f,layouts.single().layoutInput.style.fontSize.value,.1f)}finally{close(controller)}
 }
 @Test fun accountScreenHasAVisibleBackAction(){
  compose.mainClock.autoAdvance=false
  val vm=model();vm.username="Writer";vm.screen="account";val controller=render{ClientApp(vm)}
  try{compose.onNodeWithText("Account").assertIsDisplayed();compose.onNodeWithContentDescription("Back").assertIsDisplayed().performClick();assertEquals("home",vm.screen)}finally{close(controller,vm)}
 }
 @Test @Config(qualifiers="w320dp-h360dp-mdpi") fun workAccountDialogKeepsItsCancelAndLastActionReachableOnShortScreens(){
  val vm=model();vm.username="Writer";val controller=render(360){WorkAccountButton(vm,"123",menu=true)}
  try{compose.onNodeWithText("AO3 account").performClick();compose.onNodeWithText("Cancel").assertIsDisplayed();compose.onNodeWithText("Unsubscribe from work").performScrollTo().assertIsDisplayed();compose.onNodeWithText("Cancel").performClick();compose.onNodeWithText("Unsubscribe from work").assertDoesNotExist();assertNull(vm.error)}finally{close(controller,vm)}
 }
 @Test fun removingAnImportedFontRequiresConfirmationAndCancelKeepsIt(){
  val app=RuntimeEnvironment.getApplication();File(app.filesDir,"fonts").deleteRecursively();val font=ReaderFontStore(File(app.filesDir,"fonts")){true}.import(javaClass.getResourceAsStream("/reader-test-font.ttf")!!,"Reader Test.ttf");val vm=model();vm.preferences=vm.preferences.copy(fontFamily=font.id)
  val controller=render{Column{FontControls(vm)}}
  try{compose.onNodeWithText("Remove font").performClick();compose.onNodeWithText("Cancel").performClick();assertTrue(font.file.exists());assertEquals(font.id,vm.preferences.fontFamily);compose.onNodeWithText("Remove font").performClick();compose.onNodeWithText("Remove").performClick();assertFalse(font.file.exists());assertEquals("serif",vm.preferences.fontFamily)}finally{close(controller,vm)}
 }
 @Test fun deletingAReadingBookmarkRequiresConfirmationAndCancelKeepsIt(){
  val vm=model();val fic=Fic("123","Saved work","Writer");vm.selected=fic;vm.chapters=listOf(Chapter("One","Original text"));val library=ReadingLibrary(File(RuntimeEnvironment.getApplication().filesDir,"reading-library"));library.saveOffline(fic,vm.chapters);library.addBookmark(fic.id,"Keep here",0,0,0);vm.refreshBookmarks()
  val controller=render(readerVm=vm){ReaderScreen(vm)}
  try{compose.onNodeWithContentDescription("Reading options").performClick();compose.onNodeWithText("Bookmarks · 1").performScrollTo().performClick();compose.onNodeWithText("Delete").performClick();compose.onNodeWithText("Cancel").performClick();assertEquals(1,library.bookmarks(fic.id).size);compose.onNodeWithText("Delete").performClick();compose.onNode(hasText("Delete") and hasAnyAncestor(isDialog() and hasAnyDescendant(hasText("Delete reading bookmark?")))).performClick();assertTrue(library.bookmarks(fic.id).isEmpty())}finally{close(controller,vm)}
 }
}
