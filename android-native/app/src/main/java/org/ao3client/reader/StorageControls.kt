package org.ao3client.reader

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext

@Composable internal fun StorageControls(vm:ClientState){
    val context=LocalContext.current;var confirmation by remember{mutableStateOf("")};var revision by remember{mutableIntStateOf(0)}
    var exportOwner by rememberSaveable{mutableStateOf("")}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->if(uri!=null)vm.exportLocalDrafts(exportOwner){context.contentResolver.openOutputStream(uri,"wt") ?: error("Could not create draft export")}}
    fun size(bytes:Long)=android.text.format.Formatter.formatShortFileSize(context,bytes)
    val cacheBytes=remember(revision){vm.avatarCache.bytes()};val draftBytes=remember(revision){vm.savedDraftBytes()}
    val offline=vm.libraryEntries.filter{it.offline}
    Text("Storage",style=MaterialTheme.typography.titleLarge)
    Text("${offline.size} offline works · ${size(offline.sumOf{it.savedBytes})}")
    Text("${vm.importedFonts.size} imported fonts · ${size(vm.importedFontBytes())}")
    Text("Profile picture cache · ${size(cacheBytes.toLong())}")
    Text("Local draft storage · ${size(draftBytes)}")
    SkinOutlinedButton(onClick={vm.clearAvatarCache();revision++},modifier=Modifier.fillMaxWidth()){ActionLabel("Clear profile picture cache")}
    SkinOutlinedButton(onClick={exportOwner=vm.username.orEmpty();export.launch("ao3-local-drafts.json")},modifier=Modifier.fillMaxWidth()){ActionLabel("Export local drafts")}
    SkinOutlinedButton(onClick={confirmation="drafts"},enabled=!vm.toolSending && !vm.commentSending,modifier=Modifier.fillMaxWidth()){ActionLabel("Discard local drafts")}
    SkinOutlinedButton(onClick={confirmation="offline"},enabled=offline.isNotEmpty() && !vm.loading,modifier=Modifier.fillMaxWidth()){ActionLabel("Remove all offline copies")}
    if(confirmation.isNotEmpty())AlertDialog(onDismissRequest={confirmation=""},title={Text(if(confirmation=="drafts")"Discard local drafts?" else "Remove offline copies?")},text={Text(if(confirmation=="drafts")"Delete this account’s locally saved unsent text? Export a copy first if needed. AO3 drafts are unaffected." else "Remove all ${offline.size} saved works (${size(offline.sumOf{it.savedBytes})}) from this device? Favorites, bookmarks and reading positions are kept.")},confirmButton={SkinTextButton(onClick={val action=confirmation;confirmation="";if(action=="drafts")vm.discardAllDrafts() else vm.removeAllOffline();revision++}){ActionLabel("Remove")}},dismissButton={SkinTextButton(onClick={confirmation=""}){ActionLabel("Cancel")}})
}
