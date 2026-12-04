package org.ao3client.reader

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription

internal data class ReaderAccessibility(val highContrast:Boolean=false,val reduceMotion:Boolean=false,val contrast:Int=100,val brightness:Int=100,val colors:String="original") {
 fun css():String {if(contrast==100 && brightness==100 && colors=="original")return "";val mode=when(colors){"gray"->"grayscale(1)";"invert"->"invert(1)";"red-green"->"url(#ao3-rg)";"blue-yellow"->"url(#ao3-by)";else->""};return "img{filter:$mode contrast(${contrast.coerceIn(50,250)/100.0}) brightness(${brightness.coerceIn(50,150)/100.0})!important}"}
}
internal val imageColorOptions=listOf("original" to "Original","gray" to "Grayscale","invert" to "Inverted","red-green" to "Red/green contrast","blue-yellow" to "Blue/yellow contrast")
internal const val IMAGE_FILTER_DEFS="""<svg xmlns="http://www.w3.org/2000/svg" width="0" height="0" style="position:absolute;overflow:hidden" aria-hidden="true"><defs><filter id="ao3-rg" color-interpolation-filters="sRGB"><feColorMatrix type="matrix" values="1 0 0 0 0 0 1 0 0 0 .7 -.7 1 0 0 0 0 0 1 0"/></filter><filter id="ao3-by" color-interpolation-filters="sRGB"><feColorMatrix type="matrix" values=".65 -.35 .7 0 0 0 1 0 0 0 0 0 1 0 0 0 0 0 1 0"/></filter></defs></svg>"""
internal fun accessibleSkin(base:AppSkin?,dark:Boolean):AppSkin {val skin=AppSkin.preset(if(dark)"dark" else "light");return skin.copy(background=if(dark)"#000000" else "#FFFFFF",surface=if(dark)"#000000" else "#FFFFFF",text=if(dark)"#FFFFFF" else "#000000",accent=if(dark)"#FFFF00" else "#000080",onAccent=if(dark)"#000000" else "#FFFFFF",uiScale=base?.uiScale ?: 1.0,cornerRadius=base?.cornerRadius ?: skin.cornerRadius)}
@Composable internal fun AccessibilityControls(vm:ClientState){
 val a=vm.accessibility
 Text("Accessibility",style=MaterialTheme.typography.titleLarge)
 LabeledSwitch("High contrast",a.highContrast,{vm.accessibility(a.copy(highContrast=it))})
 LabeledSwitch("Reduce motion",a.reduceMotion,{vm.accessibility(a.copy(reduceMotion=it))})
 ImageAdjustmentControls(vm)
}
@Composable internal fun ImageAdjustmentControls(vm:ClientState){
 val a=vm.accessibility;var expanded by remember{mutableStateOf(false)}
 Text("Image contrast · ${a.contrast}%");Slider(a.contrast.toFloat(),{vm.accessibility(a.copy(contrast=it.toInt()))},valueRange=50f..250f,modifier=Modifier.semantics{contentDescription="Image contrast"})
 Text("Image brightness · ${a.brightness}%");Slider(a.brightness.toFloat(),{vm.accessibility(a.copy(brightness=it.toInt()))},valueRange=50f..150f,modifier=Modifier.semantics{contentDescription="Image brightness"})
 Box{MenuRow("Image colors",{expanded=true},supportingText=imageColorOptions.firstOrNull{it.first==a.colors}?.second);DropdownMenu(expanded,{expanded=false}){imageColorOptions.forEach{(key,title)->DropdownMenuItem(text={Text(title)},onClick={expanded=false;vm.accessibility(a.copy(colors=key))})}}}
 SkinOutlinedButton(onClick={vm.accessibility(a.copy(contrast=100,brightness=100,colors="original"))},modifier=Modifier.fillMaxWidth()){ActionLabel("Reset image adjustments")}
}
