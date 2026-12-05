package org.ao3client.reader
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable internal fun NewsScreen(vm:ClientState){
 var following by remember{mutableStateOf(false)};var feedUrl by remember{mutableStateOf("")}
 LaunchedEffect(vm.username){vm.loadNews()}
 val page=vm.newsPage;val blocks=remember(page){page?.let{pageBlocks(it.contentHtml,it.source)}.orEmpty()}
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("News",style=MaterialTheme.typography.headlineSmall);SkinTextButton(onClick={vm.loadNews(true)},enabled=!vm.loading){ActionLabel("Refresh")}}}
  item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(!following,{following=false},label={Text("AO3 news")},leadingIcon={Icon(ActionIcons.news,null)});FilterChip(following,{following=true},label={Text("Following")},leadingIcon={Icon(ActionIcons.feed,null)})}}
  if(following){
   item{SkinOutlinedTextField(feedUrl,{feedUrl=it},Modifier.fillMaxWidth(),label={Text("AO3 tag feed URL")},singleLine=true)}
   item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){SkinOutlinedButton(onClick={vm.addFollowingFeed(feedUrl);feedUrl=""}){ActionLabel("Add feed",ActionIcons.feed)};SkinOutlinedButton(onClick=vm::refreshFollowing,enabled=!vm.loading && vm.followingFeeds.isNotEmpty()){ActionLabel("Check updates")}}}
   items(vm.followingFeeds){path->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Text(path,Modifier.weight(1f));SkinTextButton(onClick={vm.removeFollowingFeed(path)}){ActionLabel("Remove")}}}
   if(vm.feedsRefreshed>0)item{Text("Last checked · "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date(vm.feedsRefreshed)),style=MaterialTheme.typography.labelSmall)}
   items(vm.followingUpdates,key={it.target}){update->MenuRow(update.title.ifBlank{"Work"},supportingText=update.updated,icon=ActionIcons.document,onClick={vm.openArchiveEntry(update.target)})}
  }else if(blocks.isNotEmpty())items(blocks){block->if(block.kind=="image")PageImage(block,vm.loadContentImages,vm.accessibility)else PageText(block){vm.openArchiveEntry(it)}}
  else if(page!=null)items(page.text.split(Regex("\\n\\s*\\n")).filter{it.isNotBlank()}){Text(it)}
  if(!following && page!=null)item{SkinOutlinedButton(onClick={vm.showTools("/admin_posts.rss")}){ActionLabel("News feed")}}
 }
}
