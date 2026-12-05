package org.ao3client.reader

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription

internal data class ReaderAccessibility(val highContrast:Boolean=false,val reduceMotion:Boolean=false,val contrast:Int=100,val brightness:Int=100,val colors:String="original") {
 fun css():String {if(contrast==100 && brightness==100 && colors=="original")return "";val mode=imageColorFilter(colors);return "img{filter:$mode contrast(${contrast.coerceIn(50,250)/100.0}) brightness(${brightness.coerceIn(50,150)/100.0})!important}"}
}
internal fun accessibleSkin(base:AppSkin?,dark:Boolean):AppSkin {val skin=AppSkin.preset(if(dark)"dark" else "light");return skin.copy(background=if(dark)"#000000" else "#FFFFFF",surface=if(dark)"#000000" else "#FFFFFF",text=if(dark)"#FFFFFF" else "#000000",accent=if(dark)"#FFFF00" else "#000080",onAccent=if(dark)"#000000" else "#FFFFFF",uiScale=base?.uiScale ?: 1.0,cornerRadius=base?.cornerRadius ?: skin.cornerRadius)}
@Composable internal fun AccessibilityControls(vm:ClientState){
 val a=vm.accessibility
 Text("Accessibility",style=MaterialTheme.typography.titleLarge)
 LabeledSwitch("High contrast",a.highContrast,{vm.accessibility(a.copy(highContrast=it))})
 LabeledSwitch("Reduce motion",a.reduceMotion,{vm.accessibility(a.copy(reduceMotion=it))})
 ImageAdjustmentControls(vm)
}
@Composable internal fun ImageAdjustmentControls(vm:ClientState){
 LabeledSwitch("Load web images",vm.loadContentImages,vm::loadContentImages)
 val a=vm.accessibility;var expanded by remember{mutableStateOf(false)}
 Text("Image contrast · ${a.contrast}%");Slider(a.contrast.toFloat(),{vm.accessibility(a.copy(contrast=it.toInt()))},valueRange=50f..250f,modifier=Modifier.semantics{contentDescription="Image contrast"})
 Text("Image brightness · ${a.brightness}%");Slider(a.brightness.toFloat(),{vm.accessibility(a.copy(brightness=it.toInt()))},valueRange=50f..150f,modifier=Modifier.semantics{contentDescription="Image brightness"})
 Box{MenuRow("Image vision mode",{expanded=true},supportingText=imageColorOptions.firstOrNull{it.first==imageColorKey(a.colors)}?.second);DropdownMenu(expanded,{expanded=false}){imageColorOptions.forEach{(key,title)->DropdownMenuItem(text={Text(title)},onClick={expanded=false;vm.accessibility(a.copy(colors=key))})}}}
 SkinOutlinedButton(onClick={vm.accessibility(a.copy(contrast=100,brightness=100,colors="original"))},modifier=Modifier.fillMaxWidth()){ActionLabel("Reset image adjustments")}
}
