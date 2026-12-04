@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package org.ao3client.reader

import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun readerFontFamily(vm: ClientState): FontFamily {
    val selected=vm.preferences.fontFamily
    return remember(selected,vm.importedFonts) {
        if(selected=="sans-serif") FontFamily.SansSerif
        else vm.importedFonts.firstOrNull { it.id==selected }?.let { font -> runCatching { FontFamily(Typeface.createFromFile(font.file)) }.getOrNull() } ?: FontFamily.Serif
    }
}
@Composable internal fun FontControls(vm: ClientState) {
    val context=LocalContext.current
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if(uri!=null)vm.importFont(context.contentResolver,uri) }
    var expanded by remember { mutableStateOf(false) }
    var removeId by remember { mutableStateOf<String?>(null) }
    if(vm.importedFonts.isNotEmpty())Box {
        SkinOutlinedButton(onClick={expanded=true},modifier=Modifier.fillMaxWidth()) { ActionLabel(vm.importedFonts.firstOrNull { it.id==vm.preferences.fontFamily }?.name ?: "Imported fonts",ActionIcons.textOnly,maxLines=2) }
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {vm.importedFonts.forEach { font -> DropdownMenuItem(text={Text(font.name,maxLines=2,overflow=TextOverflow.Ellipsis)},onClick={expanded=false;vm.appearance(family=font.id)}) }}
    }
    if(ReaderFontStore.validId(vm.preferences.fontFamily))LabeledCheckbox("Use imported font in interface",vm.preferences.useImportedFontInInterface,vm::interfaceFont)
    vm.fontError?.let { Text(it,color=MaterialTheme.colorScheme.error) }
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        SkinOutlinedButton(onClick={picker.launch(arrayOf("*/*"))},enabled=!vm.fontImporting) {ActionLabel(if(vm.fontImporting)"Importing…" else "Import font")}
        if(ReaderFontStore.validId(vm.preferences.fontFamily))SkinTextButton(onClick={removeId=vm.preferences.fontFamily},enabled=!vm.fontImporting) {ActionLabel("Remove font")}
    }
    removeId?.let{id->AlertDialog(onDismissRequest={removeId=null},title={Text("Remove font?")},text={Text("Remove “${vm.importedFonts.firstOrNull{it.id==id}?.name ?: "Imported font"}” from the app?")},confirmButton={SkinTextButton(onClick={removeId=null;vm.removeFont(id)}){ActionLabel("Remove")}},dismissButton={SkinTextButton(onClick={removeId=null}){ActionLabel("Cancel")}})}
}

@Composable internal fun authoringTypeface(vm:ClientState):Typeface {
    val selected=vm.preferences.fontFamily
    return remember(selected,vm.importedFonts){if(selected=="sans-serif")Typeface.SANS_SERIF else if(selected=="monospace")Typeface.MONOSPACE else vm.importedFonts.firstOrNull{it.id==selected}?.let{runCatching{Typeface.createFromFile(it.file)}.getOrNull()} ?: Typeface.SERIF}
}
