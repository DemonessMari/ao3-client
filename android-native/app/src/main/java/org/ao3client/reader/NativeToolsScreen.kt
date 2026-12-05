@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package org.ao3client.reader

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

@Composable internal fun NativeToolsScreen(vm:ClientState) {
    val page=vm.toolPage
    val context=LocalContext.current
    val resolver=context.applicationContext.contentResolver
    var pendingExport by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf("")}
    val saveExport=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(page?.download?.mime ?: "application/octet-stream")){uri->if(uri!=null)vm.saveToolExport(pendingExport){resolver.openOutputStream(uri,"wt") ?: error("Could not open this export destination.")};pendingExport=""}
    var expanded by remember(page?.source,page?.forms){mutableStateOf(if(page?.forms?.size==1)page.forms.first().key else "")}
    var previewOpen by remember{mutableStateOf(false)}
    var showLinks by remember(page?.source){mutableStateOf(false)}
    val content=remember(page?.contentHtml,page?.source){page?.let{pageBlocks(it.contentHtml,it.source)}.orEmpty()}
    fun navigate(path:String){val uri=java.net.URI(path);if(uri.host!=null && uri.host!="archiveofourown.org"){runCatching{context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(path)))}}else if(NativeTools.publicProfile(path))vm.showProfile(path) else vm.showTools(path)}
    var pageFilter by remember(page?.source){mutableStateOf("")}
    var confirmation by remember{mutableStateOf<Pair<ToolForm,ToolSubmit>?>(null)}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        if(page!=null) {
            item{FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                if(page.source.substringBefore('?').matches(Regex("/works/[0-9]+")))SkinOutlinedButton(onClick={vm.openArchiveEntry(page.source.substringBefore('?'))}){ActionLabel("Open in reader")}
                SkinOutlinedButton(onClick={vm.openWebsite(Archive.BASE+page.source)}){ActionLabel("Open page on AO3")}
                if(page.previewHtml.isNotEmpty())SkinOutlinedButton(onClick={previewOpen=true}){ActionLabel("View formatted preview")}
            }}
            page.download?.let{file->item{SkinButton(enabled=!vm.loading,onClick={pendingExport=file.id;saveExport.launch(file.filename)}){ActionLabel("Save export")}}}
            items(page.notices){Text(it)}
            if(vm.toolUncertain)item{Text("The previous request may have completed. Check AO3 before submitting again.");MenuRow("I checked AO3; allow another submission",onClick={vm.allowToolRetry()},enabled=!vm.loading)}
            if(content.any{it.kind=="image"})item{LabeledSwitch("Load web images",vm.loadContentImages,vm::loadContentImages)}
            if(content.isNotEmpty())items(content){block->if(block.kind=="image")PageImage(block,vm.loadContentImages,vm.accessibility) else PageText(block,::navigate)}
            else if(page.text.isNotBlank())items(page.text.split(Regex("\\n\\s*\\n")).filter{it.isNotBlank()}){androidx.compose.foundation.text.selection.SelectionContainer{Text(it,style=MaterialTheme.typography.bodyLarge)}}
            items(page.forms,key={it.key}){form->
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    if(page.forms.size>1)MenuRow(title=form.title,onClick={expanded=if(expanded==form.key)"" else form.key},trailing={ExpansionIcon(expanded==form.key)})
                    if(expanded==form.key) {
                        for(field in form.fields)key(field.name) {
                            val values=vm.toolDraft[form.key]?.get(field.name) ?: field.values
                            fun update(v:List<String>){vm.editToolField(form.key,field.name,v)}
                            when(field.type) {
                                "area"->if(AuthoringText.field(field.name))AuthoringEditor(form.key,field,values.firstOrNull().orEmpty(),!vm.toolSending,authoringTypeface(vm),update={update(listOf(it))}) else AccountFieldControl(form.key,field,values,!vm.toolSending,::update)
                                "file"->ToolFileControl(vm,form,field)
                                "password"->SkinOutlinedTextField(values.firstOrNull().orEmpty(),{update(listOf(it))},Modifier.fillMaxWidth(),enabled=!vm.toolSending,label={Text(field.label)},singleLine=true,visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
                                else->{val suggestion=when{field.name.contains("fandom",true)->"fandom";field.name.contains("character",true)->"character";field.name.contains("relationship",true)->"relationship";field.name.contains("freeform",true) || field.name.endsWith("[tag_string]")->"tag";else->null};if(field.type=="text" && suggestion!=null && !vm.toolSending)FilterControl(FilterField(field.name,field.label,suggestion=suggestion),values,::update,vm) else AccountFieldControl(form.key,field,values,!vm.toolSending,::update)}
                            }
                        }
                        for(section in form.sections)SkinOutlinedButton(onClick={vm.addToolSection(form.key,section.key)},enabled=!vm.toolSending && !vm.toolUncertain){ActionLabel(section.label,ActionIcons.document)}
                        HorizontalDivider()
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){form.submits.forEachIndexed{index,button->
                            val submit={if(form.method=="get")vm.submitTool(form,button) else confirmation=form to button}
                            if(index==0)SkinButton(onClick=submit,enabled=!vm.toolSending && !vm.toolUncertain){ActionLabel(button.label.ifBlank{"Submit"},icon=if(button.label.equals("Post",true))ActionIcons.publish else ActionIcons.forLabel(button.label) ?: ActionIcons.document)}
                            else SkinOutlinedButton(onClick=submit,enabled=!vm.toolSending && !vm.toolUncertain){ActionLabel(button.label.ifBlank{"Submit"},icon=if(button.label.equals("Post",true))ActionIcons.publish else ActionIcons.forLabel(button.label) ?: ActionIcons.document)}
                        }}
                    }
                }
            }
            if(page.links.isNotEmpty())item{MenuRow("Related pages · ${page.links.size}",onClick={showLinks=!showLinks},trailing={ExpansionIcon(showLinks)})}
            if(showLinks && page.links.size>8)item{SkinOutlinedTextField(pageFilter,{pageFilter=it},Modifier.fillMaxWidth(),label={Text("Find page or action")},singleLine=true)}
            if(showLinks)items(page.links.filter{it.first.contains(pageFilter,true)}){(label,path)->val external=java.net.URI(path).host?.takeIf{it!="archiveofourown.org"};MenuRow(label,icon=ActionIcons.forLabel(label) ?: ActionIcons.link,supportingText=external.orEmpty(),onClick={if(external!=null){try{context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(path)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))}catch(_:android.content.ActivityNotFoundException){vm.error="No app can open this link."}}else if(NativeTools.publicProfile(path))vm.showProfile(path) else vm.showTools(path)},enabled=!vm.toolSending)}
        }
        item{SkinOutlinedButton(onClick={vm.showTools(page?.source ?: vm.toolPath,true)},enabled=!vm.toolSending && !vm.loading){ActionLabel("Reload from AO3")}}
    }
    if(previewOpen && page!=null)FormattedReader(vm,{previewOpen=false},Chapter(page.title,"",html=page.previewHtml,workCss=page.previewCss))
    confirmation?.let{(form,button)->AlertDialog(onDismissRequest={confirmation=null},title={Text(button.label.ifBlank{"Submit to AO3?"})},text={Text("Submit these changes to AO3?")},confirmButton={SkinTextButton(onClick={confirmation=null;vm.submitTool(form,button)}){ActionLabel("Confirm")}},dismissButton={SkinTextButton(onClick={confirmation=null}){ActionLabel("Cancel")}})}
    vm.pendingTools?.let{(path,reload)->AlertDialog(onDismissRequest={vm.pendingTools=null},title={Text("Discard changes?")},text={Text("Discard this unsaved form and open the selected page?")},confirmButton={SkinTextButton(onClick={vm.pendingTools=null;vm.showTools(path,reload,true)}){ActionLabel("Discard")}},dismissButton={SkinTextButton(onClick={vm.pendingTools=null}){ActionLabel("Cancel")}})}
}

@Composable private fun ToolFileControl(vm:ClientState,form:ToolForm,field:AccountField) {
    val context=LocalContext.current;val scope=rememberCoroutineScope()
    val selected=vm.toolUploads[form.key]?.get(field.name)
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->if(uri!=null)scope.launch{
        try {
            val upload=withContext(Dispatchers.IO){val bytes=context.contentResolver.openInputStream(uri)?.use{NativeTools.readImage(it)} ?: error("Could not read this image.");NativeTools.upload(field.name,uri.lastPathSegment.orEmpty(),bytes)}
            vm.addToolUpload(form.key,upload)
        }catch(e:Exception){vm.error=e.message ?: "Could not open this image."}
    }}
    Column {Text(field.label);SkinOutlinedButton(onClick={launcher.launch("image/*")},enabled=!vm.toolSending){ActionLabel(selected?.filename ?: "Choose image",ActionIcons.picture)};if(selected!=null)SkinTextButton(onClick={vm.removeToolUpload(form.key,field.name)},enabled=!vm.toolSending){ActionLabel("Remove selected image")}}
}
