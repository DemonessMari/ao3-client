@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package org.ao3client.reader

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup

@Composable internal fun WritingScreen(vm:ClientState){
 val context=LocalContext.current;val scope=rememberCoroutineScope();var remove by remember{mutableStateOf<LocalDraft?>(null)};var summary by remember{mutableStateOf(false)};var menu by remember{mutableStateOf(false)};var exportContent by remember{mutableStateOf("")}
 LaunchedEffect(vm.username){vm.openWriting()}
 BackHandler(vm.writingId!=null){vm.closeWriting()}
 val import=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{try{val value=withContext(Dispatchers.IO){context.contentResolver.openInputStream(uri)!!.use{val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192);while(true){val n=it.read(buffer);if(n<0)break;require(out.size()+n<=8*1024*1024){"Document exceeds 8 MB"};out.write(buffer,0,n)};out.toString("UTF-8")}};val html=if(context.contentResolver.getType(uri) in setOf("text/html","application/xhtml+xml"))value else "<p>"+org.jsoup.nodes.Entities.escape(value).replace("\n","<br>")+"</p>";vm.newWriting("Imported draft",html)}catch(e:Exception){vm.error=e.message}}}
 val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/html")){uri->if(uri!=null)scope.launch{try{val content=exportContent;withContext(Dispatchers.IO){context.contentResolver.openOutputStream(uri,"wt")!!.use{it.write(content.toByteArray())}};vm.notice="Draft exported"}catch(e:Exception){vm.error=e.message}}}
 if(vm.writingId==null)LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){SkinButton(onClick={vm.newWriting()}){ActionLabel("New draft",ActionIcons.draft)};SkinOutlinedButton(onClick={import.launch(arrayOf("text/plain","text/html","application/xhtml+xml"))}){ActionLabel("Open file",ActionIcons.folder)}}}
  if(vm.username!=null)item{MenuRow("AO3 drafts",icon=ActionIcons.draft,onClick={vm.showTools("/users/${vm.username}/works/drafts")})}
  if(vm.writingDrafts.isEmpty())item{Text("No local drafts",style=MaterialTheme.typography.bodyLarge)}
  items(vm.writingDrafts,key={it.target}){draft->SkinCard(onClick={vm.selectWriting(draft)}){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text(draft.fields["work[title]"]?.firstOrNull().orEmpty().ifBlank{"Untitled draft"},style=MaterialTheme.typography.titleMedium);Text(Jsoup.parseBodyFragment(draft.fields["work[content]"]?.firstOrNull().orEmpty()).text().take(120),maxLines=2);SkinTextButton(onClick={remove=draft}){ActionLabel("Delete")}}}}
 }else Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){SkinTextButton(onClick=vm::closeWriting){ActionLabel("Drafts",ActionIcons.draft)};Box{SkinTextButton(onClick={menu=true}){ActionLabel("File",ActionIcons.folder)};DropdownMenu(menu,{menu=false}){DropdownMenuItem(text={ActionLabel("Open file",ActionIcons.folder)},onClick={menu=false;import.launch(arrayOf("text/plain","text/html"))});DropdownMenuItem(text={ActionLabel("Save",ActionIcons.download)},onClick={menu=false;if(vm.flushDrafts())vm.notice="Draft saved"});DropdownMenuItem(text={ActionLabel("Export",ActionIcons.download)},onClick={menu=false;exportContent=vm.writingBody;export.launch(vm.writingTitle.ifBlank{"draft"}.replace(Regex("[^\\p{L}\\p{N}_. -]"),"_").take(100)+".html")});DropdownMenuItem(text={Text("Summary")},onClick={menu=false;summary=!summary});DropdownMenuItem(text={ActionLabel("Prepare for posting",ActionIcons.publish)},enabled=vm.username!=null,onClick={menu=false;vm.prepareWriting()})}}}
  SkinOutlinedTextField(vm.writingTitle,{vm.editWriting(title=it)},Modifier.fillMaxWidth(),label={Text("Title")},singleLine=true)
  if(summary)SkinOutlinedTextField(vm.writingSummary,{vm.editWriting(summary=it)},Modifier.fillMaxWidth().heightIn(max=120.dp),label={Text("Summary")})
  AuthoringEditor("writing|${vm.writingId}",AccountField("work[content]","Text","area",listOf(vm.writingBody)),vm.writingBody,true,authoringTypeface(vm),Modifier.weight(1f),expanded=true,update={vm.editWriting(body=it)})
  val countBody=vm.writingBody;val plain by produceState("",countBody){kotlinx.coroutines.delay(200);value=withContext(Dispatchers.Default){Jsoup.parseBodyFragment(countBody).text()}};Text("${plain.split(Regex("\\s+")).count{it.isNotBlank()}} words · ${plain.length} characters",style=MaterialTheme.typography.labelSmall)
 }
 remove?.let{draft->AlertDialog(onDismissRequest={remove=null},title={Text("Delete local draft?")},confirmButton={SkinTextButton(onClick={vm.removeWriting(draft);remove=null}){ActionLabel("Delete")}},dismissButton={SkinTextButton(onClick={remove=null}){ActionLabel("Cancel")}})}
}

@Composable internal fun WritingReplaceDialog(vm:ClientState){
 if(vm.writingReplacePrompt)AlertDialog(onDismissRequest=vm::cancelWritingPreparation,title={Text("Replace posting draft?")},text={Text("Replace the unsent text in the posting form with this local draft?")},confirmButton={SkinTextButton(onClick={vm.prepareWriting(true)}){ActionLabel("Replace",ActionIcons.undo)}},dismissButton={SkinTextButton(onClick=vm::cancelWritingPreparation){ActionLabel("Cancel")}})
}
