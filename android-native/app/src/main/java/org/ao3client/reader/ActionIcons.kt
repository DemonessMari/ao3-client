package org.ao3client.reader

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal object ActionIcons {
    val bookmark=ImageVector.Builder("Reading bookmark",24.dp,24.dp,24f,24f).apply{path(fill=SolidColor(Color.Black)){moveTo(6f,3f);lineTo(18f,3f);lineTo(18f,22f);lineTo(12f,18f);lineTo(6f,22f);close();moveTo(8f,5f);lineTo(8f,18f);lineTo(12f,15.5f);lineTo(16f,18f);lineTo(16f,5f);close()}}.build()
    val comments=ImageVector.Builder("Comments",24.dp,24.dp,24f,24f).apply{path(fill=SolidColor(Color.Black)){moveTo(3f,3f);lineTo(21f,3f);lineTo(21f,18f);lineTo(8f,18f);lineTo(3f,23f);close();moveTo(5f,5f);lineTo(5f,18f);lineTo(7f,16f);lineTo(19f,16f);lineTo(19f,5f);close()}}.build()
    val download=ImageVector.Builder("Download",24.dp,24.dp,24f,24f).apply{path(fill=SolidColor(Color.Black)){moveTo(11f,3f);lineTo(13f,3f);lineTo(13f,12f);lineTo(17f,8f);lineTo(18.5f,9.5f);lineTo(12f,16f);lineTo(5.5f,9.5f);lineTo(7f,8f);lineTo(11f,12f);close();moveTo(4f,17f);lineTo(6f,17f);lineTo(6f,20f);lineTo(18f,20f);lineTo(18f,17f);lineTo(20f,17f);lineTo(20f,22f);lineTo(4f,22f);close()}}.build()
    val clock=ImageVector.Builder("Mark for later",24.dp,24.dp,24f,24f).apply{path(fill=SolidColor(Color.Black)){moveTo(12f,2f);arcTo(10f,10f,0f,true,true,11.99f,2f);close();moveTo(12f,4f);arcTo(8f,8f,0f,true,false,12.01f,4f);close();moveTo(11f,6f);lineTo(13f,6f);lineTo(13f,11.5f);lineTo(17f,14f);lineTo(16f,15.7f);lineTo(11f,12.5f);close()}}.build()
    fun forLabel(label:String):ImageVector? {val value=label.lowercase();return when {
        value.contains("bookmark")->bookmark
        value.startsWith("download") || value.startsWith("save offline") || value=="save current copy offline"->download
        value.contains("subscribe")->Icons.Default.Notifications
        value=="mark for later"->clock
        value=="mark as read"->Icons.Default.Check
        value=="reading appearance" || value=="reading settings"->Icons.Default.Settings
        value=="comments"->comments
        else->null
    }}
}
