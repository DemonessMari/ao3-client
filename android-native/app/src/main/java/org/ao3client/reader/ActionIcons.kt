package org.ao3client.reader

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.PathBuilder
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
    private fun outline(name:String,draw:PathBuilder.()->Unit)=ImageVector.Builder(name,24.dp,24.dp,24f,24f).apply {
        path(fill=null,stroke=SolidColor(Color.Black),strokeLineWidth=1.8f,strokeLineCap=StrokeCap.Round,strokeLineJoin=StrokeJoin.Round,pathBuilder=draw)
    }.build()
    private fun PathBuilder.bell(){moveTo(6f,15f);lineTo(6f,9f);curveTo(6f,5.7f,8.7f,3f,12f,3f);curveTo(15.3f,3f,18f,5.7f,18f,9f);lineTo(18f,15f);lineTo(21f,18f);lineTo(3f,18f);close();moveTo(10f,21f);curveTo(11f,22.3f,13f,22.3f,14f,21f)}
    val subscribe=outline("Subscribe"){bell()}
    val unsubscribe=outline("Unsubscribe"){bell();moveTo(3f,3f);lineTo(21f,21f)}
    val archiveBookmark=outline("AO3 bookmark"){moveTo(5f,3f);lineTo(20f,3f);lineTo(20f,21f);lineTo(5f,21f);curveTo(2f,21f,2f,17f,5f,17f);lineTo(20f,17f);moveTo(5f,3f);curveTo(3f,3f,3f,4f,3f,6f);lineTo(3f,19f);moveTo(12f,3f);lineTo(12f,12f);lineTo(15f,10f);lineTo(18f,12f);lineTo(18f,3f)}
    val document=outline("Document"){moveTo(5f,2f);lineTo(15f,2f);lineTo(20f,7f);lineTo(20f,22f);lineTo(5f,22f);close();moveTo(14f,2f);lineTo(14f,8f);lineTo(20f,8f);moveTo(8f,12f);lineTo(17f,12f);moveTo(8f,16f);lineTo(17f,16f)}
    val speech=outline("Read aloud"){moveTo(3f,9f);lineTo(7f,9f);lineTo(12f,4f);lineTo(12f,20f);lineTo(7f,15f);lineTo(3f,15f);close();moveTo(16f,8f);curveTo(19f,10f,19f,14f,16f,16f);moveTo(19f,5f);curveTo(24f,9f,24f,15f,19f,19f)}
    val fullscreen=outline("Fullscreen"){moveTo(9f,3f);lineTo(3f,3f);lineTo(3f,9f);moveTo(15f,3f);lineTo(21f,3f);lineTo(21f,9f);moveTo(21f,15f);lineTo(21f,21f);lineTo(15f,21f);moveTo(9f,21f);lineTo(3f,21f);lineTo(3f,15f)}
    val textOnly=outline("Text only"){moveTo(4f,5f);lineTo(20f,5f);moveTo(12f,5f);lineTo(12f,21f);moveTo(8f,21f);lineTo(16f,21f)}
    val pause=outline("Pause"){moveTo(8f,4f);lineTo(8f,20f);moveTo(16f,4f);lineTo(16f,20f)}
    val language=outline("Language"){moveTo(22f,12f);arcTo(10f,10f,0f,true,true,2f,12f);arcTo(10f,10f,0f,true,true,22f,12f);moveTo(12f,2f);curveTo(5f,7f,5f,17f,12f,22f);curveTo(19f,17f,19f,7f,12f,2f);moveTo(3f,8f);lineTo(21f,8f);moveTo(3f,16f);lineTo(21f,16f)}
    val picture=outline("Picture"){moveTo(2f,3f);lineTo(22f,3f);lineTo(22f,21f);lineTo(2f,21f);close();moveTo(3f,19f);lineTo(9f,11f);lineTo(14f,17f);lineTo(18f,13f);lineTo(21f,19f);moveTo(17f,7f);arcTo(2f,2f,0f,true,true,13f,7f);arcTo(2f,2f,0f,true,true,17f,7f)}
    val crop=outline("Crop"){moveTo(6f,2f);lineTo(6f,18f);lineTo(22f,18f);moveTo(2f,6f);lineTo(18f,6f);lineTo(18f,22f)}
    val folder=outline("Folder"){moveTo(2f,5f);lineTo(9f,5f);lineTo(12f,8f);lineTo(22f,8f);lineTo(22f,21f);lineTo(2f,21f);close()}
    val adjust=outline("Adjustments"){moveTo(3f,5f);lineTo(21f,5f);moveTo(3f,12f);lineTo(21f,12f);moveTo(3f,19f);lineTo(21f,19f);moveTo(8f,2f);lineTo(8f,8f);moveTo(15f,9f);lineTo(15f,15f);moveTo(8f,16f);lineTo(8f,22f)}
    val gift=outline("Gift"){moveTo(3f,8f);lineTo(21f,8f);lineTo(21f,12f);lineTo(3f,12f);close();moveTo(5f,12f);lineTo(5f,22f);lineTo(19f,22f);lineTo(19f,12f);moveTo(12f,8f);lineTo(12f,22f);moveTo(12f,8f);curveTo(0f,9f,5f,-3f,12f,8f);curveTo(19f,-3f,24f,9f,12f,8f)}
    val chart=outline("Statistics"){moveTo(3f,2f);lineTo(3f,21f);lineTo(22f,21f);moveTo(7f,17f);lineTo(7f,11f);moveTo(12f,17f);lineTo(12f,6f);moveTo(17f,17f);lineTo(17f,3f)}
    val palette=outline("Skin"){moveTo(21f,12f);curveTo(21f,0f,2f,0f,2f,12f);curveTo(2f,24f,16f,24f,13f,17f);curveTo(11f,12f,21f,19f,21f,12f);moveTo(7f,8f);lineTo(7.1f,8f);moveTo(12f,6f);lineTo(12.1f,6f);moveTo(17f,9f);lineTo(17.1f,9f)}
    val link=outline("Link"){moveTo(10f,7f);lineTo(13f,4f);curveTo(20f,-2f,27f,6f,19f,12f);lineTo(16f,15f);moveTo(8f,9f);lineTo(5f,12f);curveTo(-3f,18f,4f,26f,11f,20f);lineTo(14f,17f);moveTo(8f,16f);lineTo(16f,8f)}
    val key=outline("Security"){moveTo(12f,8f);arcTo(5f,5f,0f,true,true,2f,8f);arcTo(5f,5f,0f,true,true,12f,8f);moveTo(10f,12f);lineTo(20f,22f);lineTo(23f,19f);moveTo(17f,19f);lineTo(20f,16f)}
    val tag=outline("Tag"){moveTo(2f,3f);lineTo(11f,3f);lineTo(22f,14f);lineTo(13f,23f);lineTo(2f,12f);close();moveTo(6f,7f);lineTo(6.1f,7f)}
    val upload=outline("Import"){moveTo(12f,17f);lineTo(12f,3f);moveTo(6f,9f);lineTo(12f,3f);lineTo(18f,9f);moveTo(3f,17f);lineTo(3f,22f);lineTo(21f,22f);lineTo(21f,17f)}
    val undo=outline("Undo"){moveTo(3f,4f);lineTo(3f,11f);lineTo(10f,11f);moveTo(3f,11f);curveTo(9f,0f,22f,6f,21f,15f);curveTo(21f,18f,18f,21f,15f,21f)}
    val redo=outline("Redo"){moveTo(21f,4f);lineTo(21f,11f);lineTo(14f,11f);moveTo(21f,11f);curveTo(15f,0f,2f,6f,3f,15f);curveTo(3f,18f,6f,21f,9f,21f)}
    val stop=outline("Stop"){moveTo(5f,5f);lineTo(19f,5f);lineTo(19f,19f);lineTo(5f,19f);close()}
    val collapse=outline("Collapse"){moveTo(5f,15f);lineTo(12f,8f);lineTo(19f,15f)}
    val clipboard=outline("Paste"){moveTo(8f,3f);lineTo(16f,3f);lineTo(16f,7f);lineTo(8f,7f);close();moveTo(8f,5f);lineTo(4f,5f);lineTo(4f,22f);lineTo(20f,22f);lineTo(20f,5f);lineTo(16f,5f)}
    val unlink=outline("Unlink"){moveTo(10f,7f);lineTo(13f,4f);curveTo(20f,-2f,27f,6f,19f,12f);moveTo(8f,9f);lineTo(5f,12f);curveTo(-3f,18f,4f,26f,11f,20f);moveTo(3f,3f);lineTo(21f,21f)}
    val eye=outline("Vision"){moveTo(2f,12f);curveTo(7f,2f,17f,2f,22f,12f);curveTo(17f,22f,7f,22f,2f,12f);close();moveTo(16f,12f);arcTo(4f,4f,0f,true,true,8f,12f);arcTo(4f,4f,0f,true,true,16f,12f)}
    val filter=outline("Filter"){moveTo(3f,3f);lineTo(21f,3f);lineTo(14f,12f);lineTo(14f,20f);lineTo(10f,22f);lineTo(10f,12f);close()}
    val history=outline("History"){moveTo(4f,6f);curveTo(11f,-2f,22f,3f,22f,12f);curveTo(22f,25f,3f,25f,3f,14f);moveTo(3f,2f);lineTo(3f,8f);lineTo(9f,8f);moveTo(12f,7f);lineTo(12f,13f);lineTo(17f,15f)}
    val savedWork=outline("Saved work"){moveTo(11f,21f);lineTo(3f,21f);lineTo(3f,2f);lineTo(18f,2f);lineTo(18f,8f);moveTo(6f,7f);lineTo(13f,7f);moveTo(6f,11f);lineTo(10f,11f);moveTo(14f,11f);lineTo(22f,11f);lineTo(22f,23f);lineTo(18f,20f);lineTo(14f,23f);close()}
    val checklist=outline("Assignments"){moveTo(4f,3f);lineTo(20f,3f);lineTo(20f,22f);lineTo(4f,22f);close();for(y in listOf(8f,14f)){moveTo(7f,y);lineTo(8f,y+1);lineTo(10f,y-2);moveTo(13f,y);lineTo(17f,y)}}
    val flag=outline("Claim"){moveTo(4f,22f);lineTo(4f,3f);lineTo(20f,3f);lineTo(16f,8f);lineTo(20f,13f);lineTo(4f,13f)}
    val invite=outline("Invitation"){moveTo(13f,4f);lineTo(2f,4f);lineTo(2f,21f);lineTo(22f,21f);lineTo(22f,12f);moveTo(2f,5f);lineTo(12f,14f);lineTo(17f,10f);moveTo(19f,1f);lineTo(19f,9f);moveTo(15f,5f);lineTo(23f,5f)}
    val inbox=outline("Inbox"){moveTo(2f,14f);lineTo(6f,4f);lineTo(18f,4f);lineTo(22f,14f);lineTo(22f,22f);lineTo(2f,22f);close();moveTo(2f,14f);lineTo(8f,14f);lineTo(10f,17f);lineTo(14f,17f);lineTo(16f,14f);lineTo(22f,14f)}
    val people=outline("Co-creators"){moveTo(14f,7f);arcTo(4f,4f,0f,true,true,6f,7f);arcTo(4f,4f,0f,true,true,14f,7f);moveTo(2f,22f);curveTo(2f,11f,18f,11f,18f,22f);moveTo(17f,3f);curveTo(23f,3f,23f,11f,17f,11f);moveTo(20f,14f);curveTo(23f,16f,23f,19f,23f,22f)}
    val sun=outline("Light theme"){moveTo(17f,12f);arcTo(5f,5f,0f,true,true,7f,12f);arcTo(5f,5f,0f,true,true,17f,12f);moveTo(12f,1f);lineTo(12f,4f);moveTo(12f,20f);lineTo(12f,23f);moveTo(1f,12f);lineTo(4f,12f);moveTo(20f,12f);lineTo(23f,12f);moveTo(4f,4f);lineTo(6f,6f);moveTo(18f,18f);lineTo(20f,20f);moveTo(4f,20f);lineTo(6f,18f);moveTo(18f,6f);lineTo(20f,4f)}
    val moon=outline("Dark theme"){moveTo(15f,2f);curveTo(-2f,-1f,-2f,25f,15f,22f);curveTo(19f,21f,21f,18f,22f,15f);curveTo(10f,21f,4f,7f,15f,2f)}
    val textSettings=outline("Reading appearance"){moveTo(3f,4f);lineTo(15f,4f);moveTo(9f,4f);lineTo(9f,21f);moveTo(5f,21f);lineTo(13f,21f);moveTo(17f,9f);lineTo(23f,9f);moveTo(20f,6f);lineTo(20f,12f);moveTo(17f,18f);lineTo(23f,18f);moveTo(19f,15f);lineTo(19f,21f)}
    private fun alignment(name:String,mode:String)=outline(name){for(i in 0..3){val short=i%2==1 && mode!="justify";val start=if(!short || mode=="left")3f else if(mode=="right")9f else 6f;moveTo(start,4f+i*5);lineTo(start+if(short)12f else 18f,4f+i*5)}}
    val alignLeft=alignment("Align left","left");val alignCenter=alignment("Align center","center");val alignRight=alignment("Align right","right");val alignJustify=alignment("Justify","justify")
    val identity=outline("Identity"){moveTo(2f,5f);lineTo(22f,5f);lineTo(22f,20f);lineTo(2f,20f);close();moveTo(10f,10f);arcTo(2f,2f,0f,true,true,6f,10f);arcTo(2f,2f,0f,true,true,10f,10f);moveTo(5f,17f);curveTo(5f,13f,11f,13f,11f,17f);moveTo(15f,10f);lineTo(19f,10f);moveTo(15f,15f);lineTo(19f,15f)}
    val blocked=outline("Blocked users"){moveTo(22f,12f);arcTo(10f,10f,0f,true,true,2f,12f);arcTo(10f,10f,0f,true,true,22f,12f);moveTo(5f,5f);lineTo(19f,19f)}
    val muted=outline("Muted users"){moveTo(3f,9f);lineTo(7f,9f);lineTo(12f,4f);lineTo(12f,20f);lineTo(7f,15f);lineTo(3f,15f);close();moveTo(17f,9f);lineTo(23f,15f);moveTo(23f,9f);lineTo(17f,15f)}
    val publish=outline("Publish work"){moveTo(3f,3f);lineTo(21f,12f);lineTo(3f,21f);lineTo(7f,12f);close();moveTo(7f,12f);lineTo(21f,12f)}
    val draft=outline("Draft"){moveTo(4f,3f);lineTo(15f,3f);lineTo(15f,8f);moveTo(4f,3f);lineTo(4f,21f);lineTo(11f,21f);moveTo(10f,17f);lineTo(19f,8f);lineTo(23f,12f);lineTo(14f,21f);lineTo(10f,21f);close()}
    val tint=outline("Sepia theme"){moveTo(12f,2f);curveTo(9f,7f,4f,11f,4f,15f);curveTo(4f,25f,20f,25f,20f,15f);curveTo(20f,11f,15f,7f,12f,2f);close();moveTo(8f,16f);curveTo(8f,19f,11f,20f,13f,19f)}
    val notes=outline("Notes"){moveTo(3f,3f);lineTo(21f,3f);lineTo(21f,15f);lineTo(15f,21f);lineTo(3f,21f);close();moveTo(15f,21f);lineTo(15f,15f);lineTo(21f,15f);moveTo(7f,8f);lineTo(17f,8f);moveTo(7f,12f);lineTo(13f,12f)}
    val formatting=outline("Original formatting"){moveTo(3f,2f);lineTo(21f,2f);lineTo(21f,22f);lineTo(3f,22f);close();moveTo(7f,6f);lineTo(17f,6f);moveTo(12f,6f);lineTo(12f,14f);moveTo(9f,14f);lineTo(15f,14f);moveTo(7f,18f);lineTo(17f,18f)}
    val preview=outline("Preview"){moveTo(13f,21f);lineTo(3f,21f);lineTo(3f,2f);lineTo(18f,2f);lineTo(18f,8f);moveTo(20f,14f);arcTo(5f,5f,0f,true,true,10f,14f);arcTo(5f,5f,0f,true,true,20f,14f);moveTo(19f,18f);lineTo(23f,22f)}
    val books=outline("Library"){moveTo(2f,3f);lineTo(7f,3f);lineTo(7f,21f);lineTo(2f,21f);close();moveTo(9f,3f);lineTo(14f,3f);lineTo(14f,21f);lineTo(9f,21f);close();moveTo(16f,4f);lineTo(20f,3f);lineTo(23f,20f);lineTo(19f,21f);close();moveTo(3f,7f);lineTo(6f,7f);moveTo(10f,7f);lineTo(13f,7f)}
    val manage=outline("Manage works"){moveTo(14f,3f);curveTo(8f,1f,5f,7f,8f,11f);lineTo(2f,17f);curveTo(0f,20f,4f,24f,7f,21f);lineTo(13f,15f);curveTo(18f,18f,24f,13f,21f,8f);lineTo(17f,12f);lineTo(12f,7f);close()}
    val signUp=outline("Sign up"){moveTo(12f,6f);arcTo(4f,4f,0f,true,true,4f,6f);arcTo(4f,4f,0f,true,true,12f,6f);moveTo(1f,22f);curveTo(1f,11f,15f,11f,15f,22f);moveTo(19f,10f);lineTo(19f,20f);moveTo(14f,15f);lineTo(23f,15f)}
    val news=outline("News"){moveTo(3f,3f);lineTo(21f,3f);lineTo(21f,21f);lineTo(3f,21f);close();moveTo(7f,7f);lineTo(17f,7f);moveTo(7f,11f);lineTo(11f,11f);lineTo(11f,16f);lineTo(7f,16f);close();moveTo(14f,11f);lineTo(17f,11f);moveTo(14f,15f);lineTo(17f,15f);moveTo(7f,18f);lineTo(17f,18f)}
    val feed=outline("News feed"){moveTo(4f,20f);lineTo(4.1f,20f);moveTo(3f,12f);curveTo(9f,12f,12f,15f,12f,21f);moveTo(3f,4f);curveTo(14f,4f,21f,11f,21f,22f)}
    fun forLabel(label:String):ImageVector? {val value=label.trim().lowercase(java.util.Locale.ROOT);return when {
        value=="news" || value=="ao3 news"->news
        value=="news feed"->feed
        value in listOf("system","settings","account settings","reading settings","reading and translation settings")->Icons.Outlined.Settings
        value=="sepia"->tint
        value=="author notes"->notes
        value=="show original"->undo
        value in listOf("original formatting","original formatting and work skin")->formatting
        value in listOf("preview","view formatted preview")->preview
        value=="library"->books
        value=="manage works"->manage
        value=="challenge sign-ups"->signUp
        value=="save export"->download
        value.startsWith("reset") || value=="start over"->undo
        value.startsWith("save offline") -> download
        value=="save current copy offline" || value=="update offline copy"->Icons.Outlined.Refresh
        value=="account overview" || value=="pseuds" || value=="profile pictures and pseuds"->identity
        value=="blocked users"->blocked
        value=="muted users"->muted
        value=="change username"->Icons.Outlined.Edit
        value=="choose local picture"->picture
        value=="use ao3 picture"->undo
        value=="post a work"->publish
        value=="drafts"->draft
        value=="manage works"->checklist
        value=="collections" || value=="my collections"->folder
        value=="ao3 preferences" || value=="preferences"->adjust
        value=="clear profile picture cache"->Icons.Outlined.Delete
        value.startsWith("export") || value=="save full fic as text"->download
        value=="import skin"->upload
        value=="start from the beginning"->undo
        value=="previous page" || value.endsWith(" · previous page")->Icons.AutoMirrored.Outlined.KeyboardArrowLeft
        value=="next page" || value.endsWith(" · next page")->Icons.AutoMirrored.Outlined.KeyboardArrowRight
        value=="show/hide controls" || value.endsWith(" · show/hide controls")->eye
        value=="no action" || value.endsWith(" · no action")->stop
        value=="system volume" || value.endsWith(" · system volume")->speech
        value=="ao3 home"->Icons.Outlined.Home
        value=="clear website sign-in"->Icons.AutoMirrored.Outlined.ExitToApp
        value=="use website sign-in in reader"->key
        value=="profile pictures"->picture
        value=="image vision mode"->eye
        value=="filters" || value=="hide search options" || value=="edit search"->filter
        value in listOf("recent","reading history","ao3 reading history","history")->history
        value=="offline"->download
        value=="favorites"->Icons.Outlined.FavoriteBorder
        value in listOf("bookmark work","edit local bookmark","local bookmark")->savedWork
        value=="assignments"->checklist
        value=="claims"->flag
        value=="invitations"->invite
        value=="mail" || value=="webmail" || value=="open mail app"->Icons.Outlined.MailOutline
        value=="ao3 inbox" || value=="inbox"->inbox
        value=="co-creator requests"->people
        value=="light"->sun
        value=="dark"->moon
        value=="sepia"->document
        value=="reading appearance"->textSettings
        value=="left"->alignLeft
        value=="center"->alignCenter
        value=="right"->alignRight
        value=="justified"->alignJustify
        value in listOf("back to reader","previous chapter","previous work")->Icons.AutoMirrored.Outlined.KeyboardArrowLeft
        value in listOf("next chapter","next work")->Icons.AutoMirrored.Outlined.KeyboardArrowRight
        value in listOf("refresh","reload")->Icons.Outlined.Refresh
        value=="paste"->clipboard
        value=="link" || value=="open in browser"->link
        value=="unlink"->unlink
        value in listOf("select visible","ok")->Icons.Outlined.CheckCircle
        value in listOf("clear selection","cancel request","close player")->Icons.Outlined.Close
        value in listOf("remove","remove image","remove selected image","discard","clear history","clear entire ao3 history")->Icons.Outlined.Delete
        value in listOf("sign in","sign in on ao3 website")->Icons.Outlined.Person
        value=="profile picture on ao3" || value=="add layer"->picture
        value=="view series"->Icons.AutoMirrored.Outlined.List
        value=="fandoms"->folder
        value=="translate"->language
        value in listOf("load","read from here")->document
        value in listOf("block","mute")->Icons.Outlined.Warning
        value=="freeze"->key
        value=="undo"->undo
        value=="redo"->redo
        value in listOf("stop","stop speech")->stop
        value in listOf("resume","resume speech")->Icons.Outlined.PlayArrow
        value in listOf("pause","pause speech")->pause
        value in listOf("edit","edit search","new pseud","challenge sign-ups")->Icons.Outlined.Edit
        value in listOf("collapse","hide search options")->collapse
        value in listOf("block user","mute user","mark as spam","spam","reject")->Icons.Outlined.Warning
        value in listOf("not spam","approve","unfreeze","freeze")->Icons.Outlined.CheckCircle
        value in listOf("open thread")->comments
        value in listOf("open on ao3","external content on","external content off")->link
        value in listOf("open","loading fic…")->document
        value in listOf("add image","choose image")->picture
        value in listOf("work skin on","work skin off","light","dark","sepia","neos blue","neos rose","neos nebula") || value.startsWith("app skin")->palette
        value in listOf("people","new pseud")->Icons.Outlined.Person
        value in listOf("import a work","import","choose file","choose image","upload")->upload
        value in listOf("ao3 bookmarks")->archiveBookmark
        value in listOf("comment management")->comments
        value=="show original"->document
        value.startsWith("i checked ao3;")->Icons.Outlined.CheckCircle
        value=="statistics"->chart
        value in listOf("gifts","gift exchanges")->gift
        value in listOf("site and work skins","skins","skin","skin editor","import skin","export skin")->palette
        value in listOf("change password","account security")->key
        value in listOf("tag sets and nominations","tags","add tag")->tag
        value in listOf("co-creator requests","account overview","change username","blocked users","muted users","people","search people")->Icons.Outlined.Person
        value in listOf("invitations","change email")->Icons.Outlined.MailOutline
        value in listOf("assignments","claims","challenge sign-ups","confirm","submit","accept","approve")->Icons.Outlined.CheckCircle
        value in listOf("create collection","my collections","browse collections and challenges","challenges","collections and challenges")->folder
        value in listOf("related works","browse ao3","browse ao3 website","open page on ao3","ao3 website","website")->link
        value in listOf("manage works","import work","writing","add chapter","add section","preview","view formatted preview","open in reader","open / continue","read","read fic","read work")->document
        value in listOf("preferences","account preferences","image vision mode","image colors","tap zones","book-mode tap zones")->adjust
        value in listOf("reading history","history","marked for later")->clock
        value in listOf("news feed","licenses","third-party notices and licenses","privacy","about")->Icons.Outlined.Info
        value.startsWith("reload ")->Icons.Outlined.Refresh
        value.startsWith("save ") || value.startsWith("apply ")->Icons.Outlined.CheckCircle
        value in listOf("save","apply","apply and search","done")->Icons.Outlined.CheckCircle
        value in listOf("cancel","close")->Icons.Outlined.Close
        value.startsWith("reset") || value=="start over"->Icons.Outlined.Refresh
        value.contains("crop")->crop
        value in listOf("choose local picture","use ao3 picture","images","import image")->picture
        value in listOf("image adjustments","accessibility","filters","app skin")->adjust
        value=="search"->Icons.Outlined.Search
        value in listOf("library","import library backup","import skin")->folder
        value.startsWith("export") || value=="share"->Icons.Outlined.Share
        value=="import font"->textOnly
        value=="remove font" || value=="remove local bookmark"->Icons.Outlined.Delete
        value in listOf("bookmark work","edit local bookmark","local bookmark")->bookmark
        value in listOf("add comment","reply","post")->comments

        value=="unsubscribe" || value.startsWith("unsubscribe ")->unsubscribe
        value=="subscribe" || value.startsWith("subscribe ") || value in listOf("subscriptions","my subscriptions")->subscribe
        value=="report abuse"->Icons.Outlined.Warning
        value=="delete" || value.startsWith("delete ") || value in listOf("discard local drafts","remove all offline copies","remove download")->Icons.Outlined.Delete
        value in listOf("ao3 bookmark","add or edit ao3 bookmark","my ao3 bookmarks","manage ao3 bookmarks","new external bookmark","new series bookmark")->archiveBookmark
        value=="add bookmark" || value=="bookmarks" || value.startsWith("bookmarks ·")->bookmark
        value.startsWith("download") || value.startsWith("save offline") || value=="save full fic as text"->download
        value in listOf("save current copy offline","update offline copy","start from the beginning","clear profile picture cache")->Icons.Outlined.Refresh
        value in listOf("mark for later","marked for later","ao3 reading history")->clock
        value=="mark as read" || value=="check native sign-in"->Icons.Outlined.CheckCircle
        value in listOf("reading appearance","reading settings","reading and translation settings","ao3 preferences")->Icons.Outlined.Settings
        value=="comments"->comments
        value=="read aloud"->speech
        value=="fullscreen reading"->fullscreen
        value=="text only"->textOnly
        value.startsWith("translate chapter to ")->language
        value=="cancel translation"->Icons.Outlined.Close
        value=="start auto-scroll"->Icons.Outlined.PlayArrow
        value=="pause auto-scroll"->pause
        value=="give kudos" || value=="give guest kudos"->Icons.Outlined.ThumbUp
        value in listOf("account details","my profile","view my profile","profile pictures and pseuds","pseuds","ao3 account")->Icons.Outlined.Person
        value=="edit profile"->Icons.Outlined.Edit
        value=="inbox"->Icons.Outlined.MailOutline
        value=="sign out"->Icons.AutoMirrored.Outlined.ExitToApp
        value in listOf("my works","browse my works","original formatting","original formatting and work skin","author notes","news","drafts","post a work")->document
        value in listOf("series","collections")->Icons.AutoMirrored.Outlined.List
        value=="work tools"->Icons.Outlined.Build
        value in listOf("ao3 help","help and faqs","known issues","terms of service","content policy","ao3 privacy policy")->Icons.Outlined.Info
        value=="contact support"->Icons.Outlined.MailOutline
        value=="export local drafts"->Icons.Outlined.Share
        else->null
    }}
}
