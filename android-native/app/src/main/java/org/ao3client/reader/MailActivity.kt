@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.ao3client.reader

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.*
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.isSystemInDarkTheme

internal fun mailUrl(value:String):String? = runCatching{Uri.parse(value.trim()).takeIf{it.scheme=="https" && !it.host.isNullOrBlank() && it.userInfo==null && it.port in listOf(-1,443)}?.toString()}.getOrNull()
internal fun openMail(context:Context){context.startActivity(Intent(context,MailActivity::class.java))}
internal fun externalMail(context:Context){runCatching{context.startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_EMAIL))}}

private object MailWebData{var configured=false}
class MailActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){
  if(!MailWebData.configured){WebView.setDataDirectorySuffix("mail");MailWebData.configured=true}
  super.onCreate(savedInstanceState);enableEdgeToEdge()
  setContent{
   val prefs=remember{getSharedPreferences("native-mail",Context.MODE_PRIVATE)}
   val readerPrefs=remember{getSharedPreferences("native-reader",Context.MODE_PRIVATE)}
   val family=remember{val selected=readerPrefs.getString("fontFamily","");if(readerPrefs.getBoolean("useImportedFontInInterface",true))ReaderFontStore(java.io.File(filesDir,"fonts")).list().firstOrNull{it.id==selected}?.let{runCatching{androidx.compose.ui.text.font.FontFamily(android.graphics.Typeface.createFromFile(it.file))}.getOrNull()} ?: androidx.compose.ui.text.font.FontFamily.Default else androidx.compose.ui.text.font.FontFamily.Default}
   val skin=remember{runCatching{AppSkin.parse(getSharedPreferences("native-reader",Context.MODE_PRIVATE).getString("appSkin","")!!.toByteArray())}.getOrNull()}
   CompositionLocalProvider(LocalAppSkin provides skin,LocalSkinTypography provides interfaceTypography(family)){
   MaterialTheme(shapes=skin?.takeIf{it.version>=2}?.shapes() ?: Shapes(),typography=interfaceTypography(family),colorScheme=skin?.colorScheme() ?: if(readerPrefs.getString("theme","light")=="dark" || readerPrefs.getString("theme","light")=="system" && isSystemInDarkTheme())darkColorScheme()else lightColorScheme()){
    var address by remember{mutableStateOf(prefs.getString("url","").orEmpty())};var editing by remember{mutableStateOf(mailUrl(address)==null)}
    var webmail by remember{mutableStateOf(false)}
    var loading by remember{mutableStateOf(false)};var error by remember{mutableStateOf<String?>(null)};var page by remember{mutableStateOf<WebView?>(null)};var domain by remember{mutableStateOf("")};var clear by remember{mutableStateOf(false)};var menu by remember{mutableStateOf(false)}
    val inbox:MailInboxModel=androidx.lifecycle.viewmodel.compose.viewModel()
    BackHandler{if(!webmail && inbox.body!=null)inbox.body=null else if(webmail && !editing && page?.canGoBack()==true)page?.goBack()else finish()}
    DisposableEffect(Unit){onDispose{page?.stopLoading();page?.destroy();page=null}}
    Surface(Modifier.fillMaxSize()) {Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()){
     Row(Modifier.fillMaxWidth().padding(8.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
      SkinTextButton(onClick={finish()}){ActionLabel("Close")};Text("Mail",Modifier.weight(1f),style=MaterialTheme.typography.titleMedium)
      SkinTextButton(onClick={webmail=!webmail}){Text(if(webmail)"Inbox" else "Webmail")}
      Box{IconButton(onClick={menu=true}){Icon(androidx.compose.material.icons.Icons.Default.MoreVert,"Mail options")};DropdownMenu(menu,{menu=false}){if(webmail){ActionDropdownItem("Address",onClick={menu=false;editing=!editing});ActionDropdownItem("Clear sign-in",onClick={menu=false;clear=true})};ActionDropdownItem("Open mail app",onClick={menu=false;externalMail(this@MailActivity)})}}
     }
     if(!webmail)MailInboxScreen(inbox)
     if(webmail && editing)Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
      SkinOutlinedTextField(address,{address=it},Modifier.fillMaxWidth(),label={Text("Webmail HTTPS address")},singleLine=true)
      FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){listOf("Gmail" to "https://mail.google.com/","Outlook" to "https://outlook.live.com/mail/","Proton Mail" to "https://mail.proton.me/").forEach{(label,url)->SkinTextButton(onClick={address=url}){Text(label)}}}
      SkinButton(onClick={val url=mailUrl(address);if(url==null)error="Enter a complete HTTPS address." else{prefs.edit().putString("url",url).apply();editing=false;error=null;page?.loadUrl(url)}}){ActionLabel("Open mail",ActionIcons.inbox)}
      SkinOutlinedButton(onClick={externalMail(this@MailActivity)}){ActionLabel("Open mail app",ActionIcons.link)}
     }
     error?.let{Text(it,Modifier.padding(12.dp),color=MaterialTheme.colorScheme.error)}
     if(webmail && !editing){if(domain.isNotBlank())Text(domain,Modifier.padding(horizontal=16.dp,vertical=4.dp),style=MaterialTheme.typography.labelSmall);if(loading)LinearProgressIndicator(Modifier.fillMaxWidth())
      AndroidView(modifier=Modifier.fillMaxWidth().weight(1f),factory={context->WebView(context).apply{
       settings.javaScriptEnabled=true;settings.domStorageEnabled=true;settings.allowFileAccess=false;settings.allowContentAccess=false;settings.mixedContentMode=WebSettings.MIXED_CONTENT_NEVER_ALLOW
       CookieManager.getInstance().setAcceptThirdPartyCookies(this,false)
       webViewClient=object:WebViewClient(){
        override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean{if(!request.isForMainFrame)return false;val allowed=mailUrl(request.url.toString())!=null;if(!allowed)error="This link cannot open in the mail view.";return !allowed}
        override fun onPageStarted(view:WebView,url:String,favicon:android.graphics.Bitmap?){loading=true;domain=Uri.parse(url).host.orEmpty();error=null}
        override fun onPageFinished(view:WebView,url:String){loading=false;CookieManager.getInstance().flush()}
        override fun onReceivedError(view:WebView,request:WebResourceRequest,failure:WebResourceError){if(request.isForMainFrame){loading=false;error="Mail could not load. Check the address and connection."}}
       };page=this;mailUrl(address)?.let(::loadUrl)
      }},onRelease={it.stopLoading();it.destroy();if(page===it)page=null})
     }
    }}
    if(clear)AlertDialog(onDismissRequest={clear=false},title={Text("Clear mail sign-in?")},text={Text("Remove mail cookies and website data from this device?")},confirmButton={SkinTextButton(onClick={page?.stopLoading();CookieManager.getInstance().removeAllCookies{CookieManager.getInstance().flush();runOnUiThread{page?.loadUrl("about:blank");editing=true}};WebStorage.getInstance().deleteAllData();page?.clearCache(true);page?.clearHistory();clear=false}){Text("Clear")}},dismissButton={SkinTextButton(onClick={clear=false}){Text("Cancel")}})
   }}
  }
 }
}
