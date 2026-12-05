package org.ao3client.reader

import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import java.net.URI

internal data class FeedUpdate(val target:String,val title:String,val updated:String,val feed:String)
internal fun followingFeedPath(value:String):String?=runCatching{
 val url=URI(Archive.BASE).resolve(value.trim());val path=url.rawPath
 if(url.scheme!="https" || url.host!="archiveofourown.org" || url.rawUserInfo!=null || url.port !in listOf(-1,443) || url.rawQuery!=null || !Regex("/tags/[^/]+/feed(?:\\.atom)?").matches(path))null else path
}.getOrNull()
internal fun parseFollowingFeed(xml:String,source:String):List<FeedUpdate>{
 require(xml.length<=1024*1024);val root=Jsoup.parse(xml,"",Parser.xmlParser()).selectFirst("feed") ?: error("AO3 did not return a feed.");require(root.attr("xmlns")=="http://www.w3.org/2005/Atom")
 return root.select("entry").take(200).mapNotNull{entry->val target=entry.select("link[href]").firstOrNull{it.attr("rel") in listOf("","alternate")}?.attr("href")?.let{NativeTools.route(it,"")}?.takeIf{Regex("/works/[0-9]+").matches(it)} ?: return@mapNotNull null;FeedUpdate(target,entry.selectFirst("title")?.text().orEmpty().take(500),entry.selectFirst("updated")?.text().orEmpty().take(100),source)}
}
internal fun feedUpdatesJson(values:List<FeedUpdate>)=JSONArray(values.take(200).map{JSONObject().put("target",it.target).put("title",it.title).put("updated",it.updated).put("feed",it.feed)}).toString()
internal fun readFeedUpdates(value:String):List<FeedUpdate> = runCatching{val array=JSONArray(value);(0 until minOf(array.length(),200)).mapNotNull{index->val item=array.getJSONObject(index);val target=item.optString("target");val feed=followingFeedPath(item.optString("feed"));if(feed==null || !Regex("/works/[0-9]+").matches(target))null else FeedUpdate(target,item.optString("title").take(500),item.optString("updated").take(100),feed)}}.getOrDefault(emptyList())
