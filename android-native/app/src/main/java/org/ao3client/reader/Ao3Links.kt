package org.ao3client.reader

import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier

@Composable fun Ao3AccountLinks(vm:ClientState) {
    MenuRow("Open account on AO3",icon=ActionIcons.link,onClick={vm.openWebsite(if(vm.username.isNullOrBlank())Archive.BASE+"/users/login" else Archive.BASE+"/users/${Archive.encode(vm.username.orEmpty())}")})
}

@Composable fun Ao3WorkLinks(vm:ClientState,id:String) {
    MenuRow("Work tools",onClick={vm.showTools("/works/$id")})
    MenuRow("Collections",onClick={vm.showTools("/works/$id/collections")})
    MenuRow("Report abuse",onClick={vm.showTools("/abuse_reports/new?url="+Archive.encode(Archive.BASE+"/works/$id"))})
    Text("AO3 website",style=MaterialTheme.typography.titleMedium)
    MenuRow("Original formatting and work skin",onClick={vm.openWebsite(Archive.BASE+"/works/$id")})
    MenuRow("Comment management",onClick={vm.openWebsite(Archive.BASE+"/works/$id?show_comments=true#comments")})
}

@Composable internal fun NativeAccountLinks(vm:ClientState) {
    val user=vm.username.orEmpty()
    AccountLinkGroup("Writing") {
        listOf("Post a work" to "/works/new","Drafts" to "/users/$user/works/drafts","Manage works" to "/users/$user/works/show_multiple","Import a work" to "/works/new?import=true","Series" to "/users/$user/series","Gifts" to "/users/$user/gifts","Related works" to "/users/$user/related_works").forEach{(label,path)->MenuRow(label,onClick={vm.showTools(path)})}
    }
    AccountLinkGroup("Collections and challenges") {
        listOf("Collections" to "/users/$user/collections","Browse collections and challenges" to "/collections","Create collection" to "/collections/new","Tag sets and nominations" to "/users/$user/tag_sets","Assignments" to "/users/$user/assignments","Claims" to "/users/$user/claims","Challenge sign-ups" to "/users/$user/signups").forEach{(label,path)->MenuRow(label,onClick={vm.showTools(path)})}
    }
    AccountLinkGroup("Account settings") {
        MenuRow("Edit profile",onClick={vm.showAccountEditor("profile")})
        MenuRow("AO3 preferences",onClick={vm.showAccountEditor("preferences")})
        listOf("Site and work skins" to "/users/$user/skins","Statistics" to "/users/$user/stats","Co-creator requests" to "/users/$user/creatorships","Invitations" to "/users/$user/invitations","Manage AO3 bookmarks" to "/users/$user/bookmarks","Account overview" to "/users/$user","Change password" to "/users/$user/change_password","Change email" to "/users/$user/change_email","Change username" to "/users/$user/change_username").forEach{(label,path)->MenuRow(label,onClick={vm.showTools(path)})}
        listOf("pseuds" to "Profile pictures and pseuds","blocked" to "Blocked users","muted" to "Muted users").forEach{(kind,title)->MenuRow(title,onClick={vm.showArchiveList(kind)})}
    }
}

@Composable private fun AccountLinkGroup(title:String,content:@Composable ()->Unit){
    var expanded by androidx.compose.runtime.remember{androidx.compose.runtime.mutableStateOf(false)}
    MenuRow(title,onClick={expanded=!expanded},trailing={ExpansionIcon(expanded)})
    if(expanded)Column(Modifier.padding(start=12.dp,top=4.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){content()}
}
