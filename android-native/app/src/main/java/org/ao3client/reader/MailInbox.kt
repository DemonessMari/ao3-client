@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.ao3client.reader

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.util.Properties
import javax.mail.*
import javax.mail.internet.MimeMessage
import com.sun.mail.imap.IMAPFolder
import com.sun.mail.imap.IMAPMessage

internal data class MailSummary(val uid:Long,val subject:String,val from:String,val date:String)
internal data class MailBody(val subject:String,val html:String)
internal fun mailHost(value:String)=value.trim().takeIf{it.length<=253 && Regex("[A-Za-z0-9][A-Za-z0-9.-]*").matches(it)}
private fun mailProperties()=Properties().apply{setProperty("mail.store.protocol","imaps");setProperty("mail.imaps.ssl.checkserveridentity","true");setProperty("mail.imaps.connectiontimeout","15000");setProperty("mail.imaps.timeout","15000");setProperty("mail.imaps.writetimeout","15000");setProperty("mail.imaps.peek","true");setProperty("mail.imaps.partialfetch","true");setProperty("mail.imaps.fetchsize","16384")}
internal fun mailPartHtml(part:Part,depth:Int=0):String{
 if(depth>20 || part.disposition.equals(Part.ATTACHMENT,true))return ""
 if(part.isMimeType("text/html"))return (part.content as? String).orEmpty().take(1024*1024)
 if(part.isMimeType("text/plain"))return "<p>"+org.jsoup.nodes.Entities.escape((part.content as? String).orEmpty().take(1024*1024)).replace("\n","<br>")+"</p>"
 if(part.isMimeType("multipart/*")){val content=part.content as? Multipart ?: return "";val parts=(0 until minOf(content.count,100)).map{content.getBodyPart(it)};if(part.isMimeType("multipart/alternative"))return parts.asReversed().firstNotNullOfOrNull{mailPartHtml(it,depth+1).takeIf(String::isNotBlank)}.orEmpty();return parts.joinToString("\n"){mailPartHtml(it,depth+1)}.take(1024*1024)}
 return ""
}
internal class MailInboxModel(app:Application):AndroidViewModel(app){
 private val prefs=app.getSharedPreferences("native-mail",Context.MODE_PRIVATE)
 var host by mutableStateOf(prefs.getString("host","").orEmpty());var user by mutableStateOf(prefs.getString("user","").orEmpty());var folder by mutableStateOf(prefs.getString("folder","INBOX").orEmpty());var password by mutableStateOf("")
 var entries by mutableStateOf<List<MailSummary>>(emptyList());var body by mutableStateOf<MailBody?>(null);var loading by mutableStateOf(false);var error by mutableStateOf<String?>(null);var configuring by mutableStateOf(true);var images by mutableStateOf(false)
 private var listedAccount:Triple<String,String,String>?=null;private var validity:Long=0
 private var job:Job?=null;@Volatile private var connection:Store?=null
 private suspend fun <T> connect(block:(IMAPFolder)->T):T=withContext(Dispatchers.IO){val hostname=mailHost(host) ?: error("Enter an IMAP host name.");require(user.isNotBlank() && password.isNotBlank()){ "Enter your username and app password." };val account=user;val secret=password;val mailbox=folder.ifBlank{"INBOX"};require(mailbox.length<=256 && !mailbox.contains('\r') && !mailbox.contains('\n'))
  val store=Session.getInstance(mailProperties()).getStore("imaps");connection=store
  try{store.connect(hostname,993,account,secret);val inbox=store.getFolder(mailbox) as IMAPFolder;inbox.open(Folder.READ_ONLY);try{block(inbox)}finally{inbox.close(false)}}finally{connection=null;runCatching{store.close()}}
 }
 private fun request(block:suspend ()->Unit){if(loading)return;job?.cancel();job=viewModelScope.launch{loading=true;error=null;try{withTimeout(60000){block()}}catch(e:CancellationException){throw e}catch(e:Exception){error=if(e is AuthenticationFailedException)"Sign-in failed. Check whether your provider requires an app password or another sign-in method." else "Mail could not load. Check the server, folder and connection."}finally{loading=false}}}
 fun refresh(){request{val identity=Triple(host.trim(),user,folder.ifBlank{"INBOX"});val values=connect{inbox->validity=inbox.uidValidity;val count=inbox.messageCount;if(count==0)emptyList()else{val messages=inbox.getMessages(maxOf(1,count-49),count);inbox.fetch(messages,FetchProfile().apply{add(FetchProfile.Item.ENVELOPE);add(UIDFolder.FetchProfileItem.UID)});messages.reversed().map{MailSummary(inbox.getUID(it),it.subject.orEmpty().take(500),it.from?.joinToString().orEmpty().take(500),it.sentDate?.toString().orEmpty())}}};listedAccount=identity;entries=values;body=null;configuring=false;prefs.edit().putString("host",host.trim()).putString("user",user).putString("folder",folder).apply()}}
 fun open(uid:Long){request{require(listedAccount==Triple(host.trim(),user,folder.ifBlank{"INBOX"})){"Refresh this inbox first"};val value=connect{inbox->require(validity>0 && inbox.uidValidity==validity){"Mailbox changed. Refresh this inbox."};val message=inbox.getMessageByUID(uid) as? IMAPMessage ?: error("Message unavailable");message.setPeek(true);require(message.size in 0..1024*1024){"Message exceeds 1 MB"};val out=object:java.io.ByteArrayOutputStream(){override fun write(b:ByteArray,off:Int,len:Int){require(count+len<=1024*1024);super.write(b,off,len)};override fun write(b:Int){require(count<1024*1024);super.write(b)}};message.writeTo(out);val parsed=MimeMessage(Session.getInstance(Properties()),out.toByteArray().inputStream());MailBody(parsed.subject.orEmpty(),mailPartHtml(parsed))};body=value;images=false}}
 fun disconnect(){job?.cancel();password="";listedAccount=null;validity=0;entries=emptyList();body=null;configuring=true;images=false;viewModelScope.launch(Dispatchers.IO){runCatching{connection?.close()}}}
 override fun onCleared(){job?.cancel();password="";val current=connection;kotlin.concurrent.thread(isDaemon=true){runCatching{current?.close()}}}
}
@Composable internal fun MailInboxScreen(model:MailInboxModel=viewModel()){
 val context=LocalContext.current
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  if(model.configuring){
   item{SkinOutlinedTextField(model.host,{model.host=it},Modifier.fillMaxWidth(),enabled=!model.loading,label={Text("IMAP host")},singleLine=true)}
   item{SkinOutlinedTextField(model.user,{model.user=it},Modifier.fillMaxWidth(),enabled=!model.loading,label={Text("Username")},singleLine=true)}
   item{SkinOutlinedTextField(model.password,{model.password=it},Modifier.fillMaxWidth(),enabled=!model.loading,label={Text("Password or app password")},singleLine=true,visualTransformation=PasswordVisualTransformation(),keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Password))}
   item{SkinOutlinedTextField(model.folder,{model.folder=it},Modifier.fillMaxWidth(),enabled=!model.loading,label={Text("Folder")},singleLine=true)}
   item{Text("TLS · port 993. Password stays in memory for this session.",style=MaterialTheme.typography.bodySmall)}
   item{SkinButton(onClick=model::refresh,enabled=!model.loading){ActionLabel("Open inbox",ActionIcons.inbox)}}
  }else item{FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){SkinTextButton(onClick={if(model.body!=null)model.body=null else model.configuring=true}){ActionLabel(if(model.body!=null)"Inbox" else "Account",ActionIcons.inbox)};SkinTextButton(onClick=model::refresh,enabled=!model.loading){ActionLabel("Refresh")};SkinTextButton(onClick=model::disconnect){ActionLabel("Disconnect")}}}
  if(model.loading)item{LinearProgressIndicator(Modifier.fillMaxWidth())}
  model.error?.let{message->item{Text(message,color=MaterialTheme.colorScheme.error)}}
  val body=model.body
  if(body!=null){item{Text(body.subject,style=MaterialTheme.typography.titleLarge)};item{LabeledSwitch("Load message images",model.images,{model.images=it})};val blocks=pageBlocks(body.html,"https://archiveofourown.org/");items(blocks){block->if(block.kind=="image"){if(model.images)PageImage(block,true)}else PageText(block){url->runCatching{context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)))}}}
  }else if(!model.configuring){if(model.entries.isEmpty() && !model.loading)item{Text("No messages")};items(model.entries,key={it.uid}){entry->MenuRow(entry.subject.ifBlank{"No subject"},supportingText=entry.from+"\n"+entry.date,icon=ActionIcons.inbox,onClick={model.open(entry.uid)})}}
 }
}
