@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.ao3client.reader
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun NewsScreen(vm:ClientState){
 var following by rememberSaveable{mutableStateOf(false)};var feedUrl by remember{mutableStateOf("")}
 LaunchedEffect(vm.username){vm.loadNews(path=vm.newsPage?.source ?: "/admin_posts")}
 val page=vm.newsPage;val articles=remember(page){newsArticles(page?.contentHtml.orEmpty())};val pages=remember(page){page?.let(::newsPageLinks)};val blocks=remember(page){page?.let{pageBlocks(it.contentHtml,it.source)}.orEmpty()}
 val listState=rememberLazyListState();var displayedPage by rememberSaveable{mutableStateOf(page?.source)}
 LaunchedEffect(page?.source){if(displayedPage!=page?.source){listState.scrollToItem(0);displayedPage=page?.source}}
 LazyColumn(Modifier.fillMaxSize(),state=listState,contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(20.dp)){
  item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("News",style=MaterialTheme.typography.headlineSmall);SkinTextButton(onClick={vm.loadNews(true,page?.source ?: "/admin_posts")},enabled=!vm.loading){ActionLabel("Refresh")}}}
  item{FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){FilterChip(!following,{following=false},label={Text("AO3 news")},leadingIcon={Icon(ActionIcons.news,null)});FilterChip(following,{following=true},label={Text("Following")},leadingIcon={Icon(ActionIcons.feed,null)})}}
  if(following){
   item{SkinOutlinedTextField(feedUrl,{feedUrl=it},Modifier.fillMaxWidth(),label={Text("AO3 tag feed URL")},singleLine=true)}
   item{FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){SkinOutlinedButton(onClick={vm.addFollowingFeed(feedUrl);feedUrl=""}){ActionLabel("Add feed",ActionIcons.feed)};SkinOutlinedButton(onClick=vm::refreshFollowing,enabled=!vm.loading && vm.followingFeeds.isNotEmpty()){ActionLabel("Check updates")}}}
   items(vm.followingFeeds){path->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){Text(path,Modifier.weight(1f));SkinTextButton(onClick={vm.removeFollowingFeed(path)}){ActionLabel("Remove")}}}
   if(vm.feedsRefreshed>0)item{Text("Last checked · "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date(vm.feedsRefreshed)),style=MaterialTheme.typography.labelSmall)}
   items(vm.followingUpdates,key={it.target}){update->MenuRow(update.title.ifBlank{"Work"},supportingText=update.updated,icon=ActionIcons.document,onClick={vm.openArchiveEntry(update.target)})}
  }else if(articles.isNotEmpty())items(articles,key={it.target}){post->
   SkinCard(onClick={vm.showTools(post.target)},modifier=Modifier.fillMaxWidth()){
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
     Text(post.title,style=MaterialTheme.typography.titleLarge)
     if(post.date.isNotBlank())Text(post.date,style=MaterialTheme.typography.labelMedium)
     if(post.excerpt.isNotBlank())Text(post.excerpt,maxLines=5,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.bodyLarge)
    }
   }
  }else if(blocks.isNotEmpty())items(blocks){block->if(block.kind=="image")PageImage(block,vm.loadContentImages,vm.accessibility)else PageText(block){vm.openArchiveEntry(it)}}
  else if(page!=null)items(page.text.split(Regex("\\n\\s*\\n")).filter{it.isNotBlank()}){Text(it)}
  if(!following && pages!=null && (pages.first!=null || pages.second!=null))item{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){SkinOutlinedButton(onClick={pages.first?.let{vm.loadNews(true,it)}},enabled=pages.first!=null && !vm.loading,modifier=Modifier.weight(1f)){ActionLabel("Previous")};SkinOutlinedButton(onClick={pages.second?.let{vm.loadNews(true,it)}},enabled=pages.second!=null && !vm.loading,modifier=Modifier.weight(1f)){ActionLabel("Next")}}}
  if(!following && page!=null)item{SkinOutlinedButton(onClick={vm.showTools("/admin_posts.rss")}){ActionLabel("News feed")}}
 }
}
