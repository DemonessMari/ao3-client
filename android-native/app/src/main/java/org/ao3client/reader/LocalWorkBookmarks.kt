package org.ao3client.reader

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun LocalWorkBookmarkButton(vm:ClientState,fic:Fic,menu:Boolean=false){
 var open by remember(fic.id){mutableStateOf(false)};var removing by remember{mutableStateOf(false)}
 val entry=vm.libraryEntries.firstOrNull{it.fic.id==fic.id};val title=if(entry?.bookmarked==true)"Edit local bookmark" else "Bookmark work"
 if(menu)MenuRow(title,{open=true}) else SkinTextButton(onClick={open=true}){ActionLabel(title)}
 if(open){var notes by rememberSaveable(fic.id){mutableStateOf(entry?.localNotes.orEmpty())};var tags by rememberSaveable(fic.id){mutableStateOf(entry?.localTags.orEmpty())};var download by rememberSaveable{mutableStateOf(false)}
 AlertDialog(onDismissRequest={open=false},title={Text("Local bookmark")},text={Column(Modifier.fillMaxWidth().heightIn(max=400.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
  SkinOutlinedTextField(tags,{tags=it.take(2000)},label={Text("Tags")},singleLine=true,modifier=Modifier.fillMaxWidth())
  SkinOutlinedTextField(notes,{notes=it.take(10000)},label={Text("Notes")},minLines=3,modifier=Modifier.fillMaxWidth())
  if(entry?.offline!=true)LabeledCheckbox("Download an offline copy",download,{download=it})
  if(entry?.bookmarked==true)SkinTextButton(onClick={removing=true}){ActionLabel("Remove local bookmark")}
 }},confirmButton={SkinTextButton(onClick={open=false;vm.saveLocalWorkBookmark(fic,notes,tags,download)},enabled=!vm.loading){ActionLabel("Save")}},dismissButton={SkinTextButton(onClick={open=false}){ActionLabel("Cancel")}})
 }
 if(removing)AlertDialog(onDismissRequest={removing=false},title={Text("Remove local bookmark?")},text={Text("Remove its local notes and tags? Offline text and reading positions are kept.")},confirmButton={SkinTextButton(onClick={removing=false;open=false;vm.removeLocalWorkBookmark(fic)}){ActionLabel("Remove")}},dismissButton={SkinTextButton(onClick={removing=false}){ActionLabel("Cancel")}})
}
