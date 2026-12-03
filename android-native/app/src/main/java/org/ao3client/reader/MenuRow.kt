package org.ao3client.reader

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable fun MenuRow(
    title: String,
    onClick: () -> Unit,
    supportingText: String? = null,
    enabled: Boolean = true,
    trailing: @Composable (() -> Unit)? = null
) {
    SkinOutlinedButton(onClick=onClick,enabled=enabled,
        modifier=Modifier.fillMaxWidth().padding(vertical=2.dp).heightIn(min=56.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(title,style=MaterialTheme.typography.bodyLarge)
                supportingText?.takeIf{it.isNotBlank()}?.let{Text(it,style=MaterialTheme.typography.bodyMedium)}
            }
            if(trailing!=null)trailing()
            else ActionIcons.forLabel(title)?.let{Icon(it,null,Modifier.size(24.dp))}
        }
    }
}
