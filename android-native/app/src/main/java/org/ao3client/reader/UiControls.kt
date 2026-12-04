package org.ao3client.reader

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun LabeledSwitch(label:String,checked:Boolean,onChange:(Boolean)->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,compact:Boolean=false,textStyle:TextStyle=LocalTextStyle.current,accessibleLabel:String?=null) {
    Row(modifier.then(if(compact)Modifier else Modifier.fillMaxWidth()).heightIn(min=48.dp)
        .then(if(accessibleLabel==null)Modifier else Modifier.semantics{contentDescription=accessibleLabel})
        .toggleable(checked,enabled=enabled,role=Role.Switch,onValueChange=onChange),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(label,if(compact)Modifier else Modifier.weight(1f),style=textStyle,
            color=LocalContentColor.current.copy(alpha=LocalContentColor.current.alpha*if(enabled)1f else .38f))
        Switch(checked,onCheckedChange=null,enabled=enabled)
    }
}

@Composable internal fun LabeledCheckbox(label:String,checked:Boolean,onChange:(Boolean)->Unit,modifier:Modifier=Modifier,enabled:Boolean=true) {
    Row(modifier.fillMaxWidth().heightIn(min=48.dp).toggleable(checked,enabled=enabled,role=Role.Checkbox,onValueChange=onChange),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Checkbox(checked,onCheckedChange=null,enabled=enabled)
        Text(label,Modifier.weight(1f),color=LocalContentColor.current.copy(alpha=LocalContentColor.current.alpha*if(enabled)1f else .38f))
    }
}

@Composable internal fun PageNavigation(page:Int,pages:Int,enabled:Boolean,onPrevious:()->Unit,onNext:()->Unit) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        IconButton(onClick=onPrevious,enabled=enabled && page>1){Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft,"Previous page")}
        Text("$page / $pages",Modifier.weight(1f),textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.bodyMedium)
        IconButton(onClick=onNext,enabled=enabled && page<pages){Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight,"Next page")}
    }
}
