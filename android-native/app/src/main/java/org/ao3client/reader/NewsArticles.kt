package org.ao3client.reader

import org.jsoup.Jsoup
import java.net.URI

internal data class NewsArticle(val title:String,val target:String,val date:String,val excerpt:String)
internal fun newsArticles(html:String):List<NewsArticle>{
 val doc=Jsoup.parseBodyFragment(html.take(1024*1024))
 return doc.select(".news.module.group[role=article], article[role=article]").take(100).mapNotNull{post->
  if(post.parents().any{it.hasClass("userstuff")})return@mapNotNull null
  val heading=post.selectFirst("h3.heading, h2.heading, h2, h3") ?: return@mapNotNull null
  val href=heading.selectFirst("a[href]")?.attr("href") ?: return@mapNotNull null
  val target=runCatching{URI(Archive.BASE).resolve(href).takeIf{it.scheme=="https" && it.host=="archiveofourown.org" && it.userInfo==null && it.port in listOf(-1,443)}?.path?.takeIf{Regex("/admin_posts/[0-9]+").matches(it)}}.getOrNull() ?: return@mapNotNull null
  val text=post.selectFirst(".userstuff")?.text().orEmpty()
  NewsArticle(heading.text(),target,post.selectFirst("dd.published")?.text().orEmpty(),if(text.length>280)text.take(280).substringBeforeLast(' ',text.take(280))+"…" else text)
 }.distinctBy{it.target}
}
internal fun newsPageLinks(page:ToolPage):Pair<String?,String?>{
 fun number(path:String)=runCatching{val url=URI(Archive.BASE).resolve(path);if(url.scheme!="https" || url.host!="archiveofourown.org" || url.path!="/admin_posts" || url.userInfo!=null || url.port !in listOf(-1,443))null else url.rawQuery.orEmpty().split('&').firstOrNull{it.substringBefore('=')=="page"}?.substringAfter('=')?.toIntOrNull() ?: if(url.rawQuery.isNullOrEmpty())1 else null}.getOrNull()
 val current=number(page.source) ?: 1
 return page.links.firstOrNull{number(it.second)==current-1}?.second to page.links.firstOrNull{number(it.second)==current+1}?.second
}
