package org.ao3client.reader

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.widget.EditText
import android.graphics.Typeface
import android.text.*
import android.text.style.URLSpan
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import android.util.TypedValue
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp

private class AuthorEditorState(value:String){
    var editor:EditText?=null
    var synchronizing=false
    var history=AuthorHistory(AuthoringText.parse(value))
    var last=value
}

@Composable internal fun AuthoringEditor(source:String,field:AccountField,value:String,enabled:Boolean,typeface:Typeface=Typeface.DEFAULT,modifier:Modifier=Modifier,expanded:Boolean=false,update:(String)->Unit) {
    var visual by remember(source,field.name){mutableStateOf(AuthoringText.supported(value))}
    var warning by remember{mutableStateOf(false)}
    var linkDialog by remember{mutableStateOf(false)}
    var imageDialog by remember{mutableStateOf(false)}
    var imageUrl by remember{mutableStateOf("")}
    var imageAlt by remember{mutableStateOf("")}
    var imageWidth by remember{mutableStateOf("")}
    var imageHeight by remember{mutableStateOf("")}
    var invalidImage by remember{mutableStateOf(false)}
    var imageError by remember{mutableStateOf<String?>(null)}
    var importingImage by remember{mutableStateOf(false)}
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val pickImage=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null)scope.launch{importingImage=true;try{imageUrl=withContext(Dispatchers.IO){context.contentResolver.openInputStream(uri)!!.use(LocalDraftImages::import)};imageError=null;invalidImage=false}catch(e:Exception){imageError=e.message ?: "Could not open this image."}finally{importingImage=false}}}
    var invalidLink by remember{mutableStateOf(false)}
    var link by remember{mutableStateOf("")}
    var selection by remember{mutableStateOf(0 to 0)}
    val editing=remember(source,field.name){AuthorEditorState(value)}
    val onChange by rememberUpdatedState(update)
    fun changed(){editing.editor?.text?.let{val html=AuthoringText.html(it);editing.history.record(it,html);editing.last=html;onChange(editing.last)}}
    Column(modifier,verticalArrangement=Arrangement.spacedBy(12.dp)) {
        if(!expanded)Text(field.label,style=MaterialTheme.typography.titleSmall)
        Row {
            FilterChip(selected=visual,onClick={if(AuthoringText.supported(value))visual=true else warning=true},enabled=enabled,label={Text("Visual")})
            Spacer(Modifier.width(8.dp));FilterChip(selected=!visual,onClick={visual=false},enabled=enabled,label={Text("HTML")})
        }
        if(visual) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                listOf("Bold","Italic","Underline","Strike","Subscript","Superscript","Heading","Bullets","Numbered","Indent","Outdent","Quote","Left","Center","Right","Justify","LTR","RTL","Rule","Paragraph").forEach{kind->SkinTextButton(enabled=enabled,onClick={editing.editor?.let{e->
                    editing.synchronizing=true
                    try {when(kind){"LTR","RTL"->AuthoringText.direction(e.text,e.selectionStart,e.selectionEnd,kind=="RTL");"Rule"->AuthoringText.rule(e.text,e.selectionStart,e.selectionEnd)
                        "Bold","Italic","Underline","Strike","Subscript","Superscript"->AuthoringText.toggle(e.text,e.selectionStart,e.selectionEnd,kind)
                        else->AuthoringText.paragraph(e.text,e.selectionStart,e.selectionEnd,kind)}}finally{editing.synchronizing=false}
                    changed();e.invalidate()
                }}){Text(kind)}}
                SkinTextButton(enabled=enabled,onClick={editing.editor?.let{e->val at=e.selectionStart.coerceAtLeast(0);val old=e.text.getSpans((at-1).coerceAtLeast(0),(at+1).coerceAtMost(e.length()),AuthorImage::class.java).firstOrNull{e.text.getSpanStart(it)==at || e.text.getSpanEnd(it)==at}
                    selection=if(old!=null)e.text.getSpanStart(old) to e.text.getSpanEnd(old) else at to e.selectionEnd.coerceAtLeast(at);imageUrl=old?.url.orEmpty();imageAlt=old?.alt.orEmpty();imageWidth=old?.width.orEmpty();imageHeight=old?.height.orEmpty();invalidImage=false;imageError=null;e.clearFocus();imageDialog=true}}){Text("Image")}
                SkinTextButton(enabled=enabled,onClick={editing.editor?.onTextContextMenuItem(android.R.id.paste)}){ActionLabel("Paste")}
                listOf("Undo","Redo").forEach{action->SkinTextButton(enabled=enabled,onClick={val text=if(action=="Undo")editing.history.undo() else editing.history.redo();if(text!=null)editing.editor?.let{e->editing.synchronizing=true;e.setText(text);e.setSelection(e.length());editing.synchronizing=false;editing.last=AuthoringText.html(e.text);onChange(editing.last)}}){ActionLabel(action)}}
                SkinTextButton(enabled=enabled,onClick={editing.editor?.let{e->if(e.selectionStart>=0 && e.selectionEnd>e.selectionStart){selection=e.selectionStart to e.selectionEnd;link=e.text.getSpans(e.selectionStart,e.selectionEnd,URLSpan::class.java).firstOrNull()?.url.orEmpty();invalidLink=false;e.clearFocus();linkDialog=true}}}){ActionLabel("Link")}
                SkinTextButton(enabled=enabled,onClick={editing.editor?.let{e->val at=e.selectionStart.coerceAtLeast(0);val old=e.text.getSpans(at,(at+1).coerceAtMost(e.length()),URLSpan::class.java).firstOrNull();val start=if(e.selectionEnd>at)at else old?.let{e.text.getSpanStart(it)} ?: at;val end=if(e.selectionEnd>at)e.selectionEnd else old?.let{e.text.getSpanEnd(it)} ?: at;AuthoringText.link(e.text,start,end,"");changed()}}){ActionLabel("Unlink")}

            }
            SkinRole("inputs") {
            val rule=skinRule("inputs");val density=LocalDensity.current
            val foreground=MaterialTheme.colorScheme.onSurface.copy(alpha=if(enabled)1f else .38f).toArgb();val background=MaterialTheme.colorScheme.surface.toArgb()
            val font=with(density){MaterialTheme.typography.bodyLarge.fontSize.toPx()};val inset=with(density){16.dp.roundToPx()}
            val shape=skinShape("inputs");val width=rule.number("borderWidth",1.0).dp;val border=if(width.value==0f)androidx.compose.ui.graphics.Color.Transparent else rule.color("border",MaterialTheme.colorScheme.outline)
            AndroidView(modifier=(if(expanded)Modifier.fillMaxWidth().weight(1f) else Modifier.fillMaxWidth().heightIn(min=180.dp,max=360.dp)).padding(rule.number("padding",0.0).dp).clip(shape).border(width,border,shape),factory={context->object:EditText(context){override fun onTextContextMenuItem(id:Int):Boolean {
                    if(id==android.R.id.paste){val clip=(context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip;val html=if(clip!=null && clip.itemCount>0)clip.getItemAt(0).htmlText else null;val formatted=html?.let(AuthoringText::pasteHtml)
                        if(formatted!=null){val a=selectionStart.coerceAtLeast(0);val b=selectionEnd.coerceAtLeast(a);text.replace(a,b,formatted);return true}}
                    return super.onTextContextMenuItem(if(id==android.R.id.paste)android.R.id.pasteAsPlainText else id)
                }}.apply {
                minLines=if(expanded)1 else 6;maxLines=if(expanded)Int.MAX_VALUE else 12;gravity=android.view.Gravity.TOP;isSingleLine=false;setHorizontallyScrolling(false);setPadding(inset,inset,inset,inset);contentDescription="Visual editor: ${field.label}"
                inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                setText(AuthoringText.parse(value));editing.last=value;editing.history=AuthorHistory(text);editing.editor=this
                addTextChangedListener(object:TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){};override fun afterTextChanged(s:Editable?){if(s!=null && !editing.synchronizing){val html=AuthoringText.html(s);editing.history.record(s,html);editing.last=html;onChange(editing.last)}}})
            }},update={e->e.isEnabled=enabled;e.setTextColor(foreground);e.highlightColor=androidx.core.graphics.ColorUtils.setAlphaComponent(foreground,64);if(android.os.Build.VERSION.SDK_INT>=29){e.textCursorDrawable?.mutate()?.setTint(foreground);e.textSelectHandleLeft?.mutate()?.setTint(foreground);e.textSelectHandleRight?.mutate()?.setTint(foreground);e.textSelectHandle?.mutate()?.setTint(foreground)};e.setBackgroundColor(background);e.setTextSize(TypedValue.COMPLEX_UNIT_PX,font);e.setPadding(inset,inset,inset,inset);e.typeface=typeface;if(value!=editing.last){editing.synchronizing=true;e.setText(AuthoringText.parse(value));editing.last=value;editing.history=AuthorHistory(e.text);editing.synchronizing=false}})
            }
        } else SkinOutlinedTextField(value,{editing.last=it;update(it)},if(expanded)Modifier.fillMaxWidth().weight(1f)else Modifier.fillMaxWidth().heightIn(max=360.dp),enabled=enabled,label={Text("HTML source")},minLines=6)
    }
    if(warning)AlertDialog(onDismissRequest={warning=false},title={Text("HTML formatting")},text={Text("This content uses formatting the visual editor cannot preserve. Keep editing it as HTML.")},confirmButton={SkinTextButton(onClick={warning=false}){ActionLabel("OK")}})
    if(imageDialog)AlertDialog(onDismissRequest={imageDialog=false},title={Text("Image")},text={Column(Modifier.fillMaxWidth().heightIn(max=360.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
        SkinOutlinedButton(onClick={pickImage.launch(arrayOf("image/*"))},enabled=!importingImage){ActionLabel(if(importingImage)"Opening image…" else "Choose local image",ActionIcons.forLabel("Profile pictures"))}
        if(LocalDraftImages.local(imageUrl)){val bitmap=remember(imageUrl){LocalDraftImages.decode(imageUrl)};DisposableEffect(bitmap){onDispose{bitmap?.recycle()}};if(bitmap!=null)Image(bitmap.asImageBitmap(),imageAlt,Modifier.fillMaxWidth().heightIn(max=140.dp));Text("Local image")}
        imageError?.let{Text(it,color=MaterialTheme.colorScheme.error)}
        SkinOutlinedTextField(if(LocalDraftImages.local(imageUrl))"" else imageUrl,{imageUrl=it;invalidImage=false},label={Text("HTTPS URL")},supportingText={if(invalidImage)Text("Use a complete HTTPS image URL and positive pixel dimensions.")},singleLine=true)
        SkinOutlinedTextField(imageAlt,{imageAlt=it},label={Text("Description")})
        SkinOutlinedTextField(imageWidth,{imageWidth=it;invalidImage=false},label={Text("Width (optional)")},singleLine=true)
        SkinOutlinedTextField(imageHeight,{imageHeight=it;invalidImage=false},label={Text("Height (optional)")},singleLine=true)
    }},confirmButton={SkinTextButton(onClick={if(!importingImage && AuthoringText.imageUrl(imageUrl) && (LocalDraftImages.local(imageUrl) || java.net.URI(imageUrl).scheme=="https") && listOf(imageWidth,imageHeight).all{it.isEmpty() || it.matches(Regex("[0-9]{1,4}")) && it.toInt()>0}){if(value.length+imageUrl.length>6*1024*1024){imageError="Draft is too large. Export it before adding more images.";return@SkinTextButton};editing.editor?.let{e->editing.synchronizing=true;try{AuthoringText.insertImage(e.text,selection.first,selection.second,imageUrl,imageAlt,imageWidth,imageHeight)}finally{editing.synchronizing=false};changed()};imageDialog=false}else invalidImage=true}){ActionLabel("Save")}},dismissButton={SkinTextButton(onClick={imageDialog=false}){ActionLabel("Cancel")}})
    if(linkDialog)AlertDialog(onDismissRequest={linkDialog=false},title={Text("Link")},text={SkinOutlinedTextField(link,{link=it;invalidLink=false},label={Text("HTTPS URL")},supportingText={if(invalidLink)Text("Enter a complete HTTPS link.")},singleLine=true)},confirmButton={SkinTextButton(onClick={val safe=link.isBlank() || runCatching{val u=java.net.URI(link);u.scheme=="https" && !u.host.isNullOrBlank() && u.userInfo==null}.getOrDefault(false);if(safe){editing.editor?.let{e->AuthoringText.link(e.text,selection.first,selection.second,link);changed()};linkDialog=false}else invalidLink=true}){ActionLabel("Save")}},dismissButton={SkinTextButton(onClick={linkDialog=false}){ActionLabel("Cancel")}})
}
