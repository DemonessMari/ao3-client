package org.ao3client.reader

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import android.content.Intent
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.core.net.toUri

@Composable internal fun FormattedReader(vm:ClientState,onClose:()->Unit,preview:Chapter?=null) {
    val context=LocalContext.current
    var player by remember{mutableStateOf<String?>(null)}
    val chapter=preview ?: vm.chapters[vm.chapter]
    val players=remember(chapter){readingEmbedTargets(chapter.html)}
    val workId=if(preview!=null)"preview" else vm.selected?.id ?: return
    var workSkin by remember {mutableStateOf(vm.storage.getBoolean("formattedWorkSkin",true))}
    var external by remember{mutableStateOf(false)}
    var externalConsent by remember{mutableStateOf(false)}
    val externalState=rememberUpdatedState(external)
    val imagesState=rememberUpdatedState(vm.loadContentImages)
    val resources=remember(vm.chapter){ExternalReading()}
    val colors=MaterialTheme.colorScheme
    fun hex(value:androidx.compose.ui.graphics.Color)="#%06x".format(value.toArgb() and 0xffffff)
    val font by produceState<ByteArray?>(null,vm.preferences.fontFamily,vm.importedFonts) {value=withContext(Dispatchers.IO){vm.importedFonts.firstOrNull{it.id==vm.preferences.fontFamily}?.file?.takeIf{it.length()<=ReaderFontStore.MAX_BYTES}?.readBytes()}}
    val document=remember(chapter,workSkin,external,vm.preferences,vm.accessibility,colors.background,colors.onBackground,font,vm.loadContentImages) {formattedDocument(chapter,hex(colors.background),hex(colors.onBackground),vm.preferences.fontSize,vm.preferences.lineSpacing.toDouble(),vm.preferences.margin,workSkin,font,vm.preferences.fontFamily,external,vm.accessibility,images=vm.loadContentImages)}
    val progressKey="formatted.${workId}.${vm.chapter}"
    var restored by remember(vm.chapter){mutableStateOf(false)}
    var loadGeneration by remember(vm.chapter){mutableIntStateOf(0)}
    val view=remember(vm.chapter) {runCatching {object:WebView(context) {
        override fun onScrollChanged(l:Int,t:Int,oldl:Int,oldt:Int) {
            super.onScrollChanged(l,t,oldl,oldt)
            val range=(contentHeight*scale-height).toInt()
            if(preview==null && range>0 && restored){val fraction=(t.toFloat()/range).coerceIn(0f,1f);vm.storage.edit().putFloat(progressKey,fraction).apply();vm.formattedProgress(fraction.toDouble())}
        }
    }}.getOrNull()}
    DisposableEffect(view) {onDispose {resources.close();view?.stopLoading();view?.destroy()}}
    var adjustments by remember{mutableStateOf(false)}
    if(adjustments)AlertDialog(onDismissRequest={adjustments=false},title={Text("Image adjustments")},text={Column(Modifier.fillMaxWidth().heightIn(max=(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp*.6f).dp).verticalScroll(rememberScrollState())){ImageAdjustmentControls(vm)}},confirmButton={SkinTextButton(onClick={adjustments=false}){ActionLabel("Done")}})
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.fillMaxSize()) {Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            var options by remember{mutableStateOf(false)}
            Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                IconButton(onClick=onClose){Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,"Back to reader")}
                Text(chapter.title,Modifier.weight(1f).padding(horizontal=8.dp),style=MaterialTheme.typography.titleMedium,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Box{IconButton(onClick={options=true}){Icon(androidx.compose.material.icons.Icons.Default.MoreVert,"Reading options")}
                    DropdownMenu(options,{options=false}){
                        DropdownMenuItem(text={ActionLabel(if(workSkin)"Work skin on" else "Work skin off")},onClick={workSkin=!workSkin;vm.storage.edit().putBoolean("formattedWorkSkin",workSkin).apply()})
                        DropdownMenuItem(text={ActionLabel(if(vm.loadContentImages)"Web images on" else "Web images off",ActionIcons.picture)},onClick={vm.loadContentImages(!vm.loadContentImages)})
                        DropdownMenuItem(text={ActionLabel(if(external)"External content on" else "External content off")},onClick={options=false;if(external){external=false;resources.cancelRequests()}else externalConsent=true})
                        DropdownMenuItem(text={ActionLabel("Image adjustments")},onClick={options=false;adjustments=true})
                        Row(Modifier.padding(horizontal=12.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){Text("Text size · ${vm.preferences.fontSize}",Modifier.weight(1f));SkinTextButton(onClick={vm.fontSize(vm.preferences.fontSize-1)}){Text("A−")};SkinTextButton(onClick={vm.fontSize(vm.preferences.fontSize+1)}){Text("A+")}}
                    }
                }
            }
            if(view==null)Text("Android System WebView is unavailable.",Modifier.padding(16.dp))
            else key(view) {AndroidView(modifier=Modifier.weight(1f).fillMaxWidth(),factory={
                view.apply {
                    settings.apply {javaScriptEnabled=false;domStorageEnabled=false;allowFileAccess=false;allowContentAccess=false;blockNetworkLoads=true;mediaPlaybackRequiresUserGesture=true;setSupportZoom(true);builtInZoomControls=true;displayZoomControls=false}
                    webViewClient=object:WebViewClient() {
                        override fun shouldInterceptRequest(v:WebView,r:WebResourceRequest):WebResourceResponse? {
                            if(r.url.scheme in listOf("data","about"))return null
                            if((externalState.value || imagesState.value) && r.method=="GET")try{val response=resources.open(r.url.toString(),r.requestHeaders["Range"]);if(!externalState.value && !response.mime.startsWith("image/")){response.stream.close();return WebResourceResponse("text/plain","UTF-8",java.io.ByteArrayInputStream(byteArrayOf()))};return WebResourceResponse(response.mime,response.encoding,response.status,if(response.status==206)"Partial Content" else "OK",response.headers,response.stream)}catch(_:Exception){}
                            return WebResourceResponse("text/plain","UTF-8",java.io.ByteArrayInputStream(byteArrayOf()))
                        }
                        override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest):Boolean {
                            if(r.url.fragment!=null && r.url.toString().substringBefore('#')==v.url.orEmpty().substringBefore('#'))return false
                            if(r.hasGesture() && runCatching{java.net.URI(r.url.toString()) in players}.getOrDefault(false)){player=r.url.toString();return true}
                            if(r.hasGesture() && r.url.scheme in listOf("https","http"))runCatching {context.startActivity(Intent(Intent.ACTION_VIEW,r.url))}
                            return true
                        }
                        override fun onPageFinished(v:WebView,url:String) {val fraction=if(preview!=null)0f else vm.storage.getFloat(progressKey,readingFraction(chapter.text,vm.positionIndex,vm.bookOffset).toFloat());val generation=loadGeneration;v.postDelayed({if(generation==loadGeneration){v.scrollTo(0,((v.contentHeight*v.scale-v.height).coerceAtLeast(0f)*fraction).toInt());restored=true}},150)}
                    }
                }
            },update={it.settings.blockNetworkLoads=!(external || vm.loadContentImages);if(it.tag!=document){restored=false;loadGeneration++;it.tag=document;it.loadDataWithBaseURL("https://archiveofourown.org/works/${workId}",document,"text/html","UTF-8",null)}})}
            if(preview==null)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                SkinTextButton(onClick={vm.changeChapter(vm.chapter-1)},enabled=vm.chapter>0){ActionLabel("Previous chapter")}
                Text("${vm.chapter+1} / ${vm.chapters.size}",Modifier.padding(vertical=12.dp))
                SkinTextButton(onClick={vm.changeChapter(vm.chapter+1)},enabled=vm.chapter<vm.chapters.lastIndex){ActionLabel("Next chapter")}
            }
        }}
    }
    if(externalConsent)AlertDialog(onDismissRequest={externalConsent=false},title={Text("Load external content?")},text={Text("Styles, fonts and media will contact their hosts.")},confirmButton={SkinTextButton(onClick={externalConsent=false;external=true}){ActionLabel("Load")}},dismissButton={SkinTextButton(onClick={externalConsent=false}){ActionLabel("Cancel")}})

    player?.let{url->EmbeddedPlayer(url){player=null}}

}
