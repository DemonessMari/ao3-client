package org.ao3client.reader

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE)
class WritingRecoveryTest{
 @Test fun preparingWritingDoesNotOverwriteRecoveredPostingTextWithoutConfirmation()=runBlocking{
  Dispatchers.setMain(Dispatchers.Unconfined)
  val app=RuntimeEnvironment.getApplication();val form=javaClass.classLoader!!.getResource("native-tools-work.html")!!.readText();val other="<nav id='greeting'><a href='/users/Writer'>Writer</a><a href='/users/logout'>Out</a></nav><div id='main'><h2 class='heading'>News</h2><p>News text</p></div>"
  val vm=ClientState(app,false,{prefs->Archive(prefs,connectionFactory={url->object:java.net.HttpURLConnection(url){override fun connect(){};override fun disconnect(){};override fun usingProxy()=false;override fun getResponseCode()=200;override fun getInputStream():java.io.InputStream{check(requestMethod=="GET");return (if(url.path=="/works/new")form else other).byteInputStream()};override fun getHeaderFields():Map<String,List<String>> = emptyMap()}})})
  suspend fun loaded(source:String){withTimeout(5000){while(vm.loading || vm.toolPage?.source!=source){assertNull(vm.error);delay(10)}};assertNull(vm.error)}
  try{
   vm.username="Writer";vm.showTools("/works/new");loaded("/works/new")
   val key=vm.toolPage!!.forms.first{f->f.fields.any{it.name=="work[title]"}}.key
   vm.editToolField(key,"work[title]",listOf("Recovered title"));assertTrue(vm.flushDrafts());vm.showTools("/admin_posts");loaded("/admin_posts")
   vm.newWriting("New local title","<p>New text</p>");vm.prepareWriting();loaded("/works/new")
   assertTrue(vm.writingReplacePrompt);assertEquals(listOf("Recovered title"),vm.toolDraft[key]?.get("work[title]"))
   vm.cancelWritingPreparation();assertFalse(vm.writingReplacePrompt);assertEquals(listOf("Recovered title"),vm.toolDraft[key]?.get("work[title]"))
  }finally{vm.discardAllDrafts();vm.viewModelScope.cancel();Dispatchers.resetMain()}
 }
}
