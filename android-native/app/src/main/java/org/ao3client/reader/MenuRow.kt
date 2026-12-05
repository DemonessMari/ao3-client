package org.ao3client.reader

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable fun MenuRow(
    title: String,
    onClick: () -> Unit,
    supportingText: String? = null,
    enabled: Boolean = true,
    trailing: @Composable (() -> Unit)? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = ActionIcons.forLabel(title)
) {
    val scale=skinRule("buttons").number("textScale",1.0).toFloat()
    fun scaled(style:androidx.compose.ui.text.TextStyle)=style.copy(fontSize=style.fontSize*scale,lineHeight=style.lineHeight*scale)
    SkinOutlinedButton(onClick=onClick,enabled=enabled,
        modifier=Modifier.fillMaxWidth().padding(vertical=4.dp).heightIn(min=56.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text(title,style=scaled(LocalSkinTypography.current.bodyLarge))
                supportingText?.takeIf{it.isNotBlank()}?.let{Text(it,style=scaled(LocalSkinTypography.current.bodyMedium))}
            }
            if(trailing!=null)trailing()
            else icon?.let{Icon(it,null,Modifier.size(24.dp))}
        }
    }
}

@Composable internal fun ActionLabel(title:String,fallback:androidx.compose.ui.graphics.vector.ImageVector?=null,maxLines:Int=Int.MAX_VALUE,icon:androidx.compose.ui.graphics.vector.ImageVector?=ActionIcons.forLabel(title) ?: fallback) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        icon?.let{Icon(it,null,Modifier.size(20.dp))}
        Text(title,maxLines=maxLines,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Composable internal fun ActionDropdownItem(title:String,onClick:()->Unit) {
    val icon=ActionIcons.forLabel(title)
    DropdownMenuItem(text={Text(title)},onClick=onClick,
        leadingIcon=icon?.let{image->{Icon(image,null)}})
}

@Composable internal fun ExpansionIcon(expanded:Boolean) {
    Icon(if(expanded) androidx.compose.material.icons.Icons.Outlined.KeyboardArrowUp else androidx.compose.material.icons.Icons.Outlined.KeyboardArrowDown,if(expanded) "Collapse" else "Expand")
}
