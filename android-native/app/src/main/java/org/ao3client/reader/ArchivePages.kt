package org.ao3client.reader

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.net.URI

internal data class ArchiveEntry(val id:String,val title:String,val body:String,val target:String="",val actions:List<String> = emptyList(),val selection:String="",val unread:Boolean=false)
internal data class ArchivePage(val title:String,val entries:List<ArchiveEntry>,val page:Int,val pages:Int,val description:String="")
internal data class PageAction(val path:String,val fields:Map<String,String>)
internal fun ao3Path(value:String):String?=runCatching {val u=URI(Archive.BASE).resolve(value);u.path.takeIf{u.scheme=="https" && u.host=="archiveofourown.org" && u.port in listOf(-1,443) && u.userInfo==null && u.fragment==null}}.getOrNull()
private fun Element.trusted()=(listOf(this)+parents()).none{it.hasClass("userstuff")}
private fun entryTarget(root:Element):String=root.select("a[href]").firstOrNull {it.trusted() && ao3Path(it.attr("href"))?.matches(Regex("/(?:works/[0-9]+(?:/chapters/[0-9]+)?|series/[0-9]+|users/[A-Za-z0-9_]+(?:/pseuds/[^/]+)?)"))==true}?.let{ao3Path(it.attr("href"))}.orEmpty()
internal fun archivePageRoute(kind:String,user:String,id:String=""):String {
    require(user.isEmpty() || user.matches(Regex("[A-Za-z0-9_]+")))
    return when(kind){"media"->"/media";"fandoms"->{require(id.isNotBlank() && id !in listOf(".","..") && '/' !in id);"/media/${Archive.encode(id).replace("+","%20")}/fandoms"};"pseuds","blocked","muted"->{require(user.isNotBlank());"/users/$user/$kind"+if(kind=="pseuds")"" else "/users"};"history"->{require(user.isNotBlank());"/users/$user/readings"};"series"->{require(id.matches(Regex("[0-9]+")));"/series/$id"};"bookmarks","subscriptions","inbox"->{require(user.isNotBlank());"/users/$user/$kind"};else->error("Unknown AO3 list.")}
}
internal fun parseArchivePage(html:String,kind:String,user:String,id:String,page:Int):ArchivePage {
    require(html.length<=8*1024*1024){"AO3 page is too large."}
    if(kind !in listOf("series","media","fandoms"))require(ArchiveParser.sessionIdentity(html)==user){"AO3 could not verify this account. Check native sign-in."}
    val doc=visibleListingDocument(html)
    val marker=when(kind){"series"->"series-show";"bookmarks"->"bookmarks-index";"subscriptions"->"subscriptions-index";"inbox"->"inbox-show";"history"->"readings-index";"media"->"media-index";"fandoms"->"fandoms-index";"pseuds"->"pseuds-index";"blocked","muted"->"";else->error("Unknown AO3 list.")}
    val main=doc.select(if(marker.isEmpty())"#main" else "#main.$marker").firstOrNull{it.trusted()} ?: error("AO3 did not return this list. Open it on AO3 to check availability.")
    if(kind=="history")require(doc.select(".error").none{it.trusted()}){"AO3 reported an error while updating reading history."}
    val title=main.select("h2.heading").firstOrNull{it.trusted()}?.text().orEmpty().ifBlank{kind.replaceFirstChar{it.uppercase()}}
    if(kind in listOf("blocked","muted"))require(main.select("form[method=get]").any{it.trusted() && ao3Path(it.attr("action"))=="/users/$user/$kind/users/confirm_${if(kind=="blocked")"block" else "mute"}"}){"AO3 did not return this account list."}
    val entries=when(kind){
        "media"->main.select("h3.heading a[href]").filter{it.trusted() && ao3Path(it.attr("href"))?.matches(Regex("/media/[^/]+/fandoms"))==true}.map{ArchiveEntry(it.attr("href"),it.text(),"",ao3Path(it.attr("href")).orEmpty())}
        "fandoms"->main.select("ol.alphabet.fandom.index a[href]").filter{it.trusted() && ao3Path(it.attr("href"))?.matches(Regex("/tags/[^/]+/works"))==true}.mapIndexed{index,link->ArchiveEntry("fandom-$index",link.text(),"","/works/search?"+Archive.encode("work_search[fandom_names]")+"="+Archive.encode(link.text()))}
        "pseuds","blocked","muted"->main.select("ul.pseud.index > li").filter{it.trusted()}.mapIndexed{index,item->
            val heading=item.select("h4.heading").firstOrNull{it.trusted()}
            var key="entry-$index";var action=""
            for(link in item.select("a[href]").filter{it.trusted()}) {
                val path=ao3Path(link.attr("href")) ?: continue
                if(kind=="pseuds"){val id=Regex("/users/"+Regex.escape(user)+"/pseuds/([^/]+)/edit").matchEntire(path)?.groupValues?.get(1);if(id!=null){key=id;action="Edit pseud"}}
                else {
                    val id=Regex("/users/"+Regex.escape(user)+"/$kind/users/([0-9]+)/confirm_${if(kind=="blocked")"unblock" else "unmute"}").matchEntire(path)?.groupValues?.get(1)
                    if(id!=null){key=id;action=if(kind=="blocked")"Unblock" else "Unmute"}
                }
            }
            ArchiveEntry(key,heading?.text().orEmpty(),item.selectFirst("blockquote.userstuff")?.text().orEmpty(),heading?.let(::entryTarget).orEmpty(),if(action.isEmpty())emptyList() else listOf(action))
        }

        "history"->main.select("ol.reading.work > li.reading.work").filter{it.trusted()}.mapIndexed{index,item->
            val heading=item.select("h4.heading").firstOrNull{it.trusted()}
            val form=item.select("form").firstOrNull{f->
                val key=ao3Path(f.attr("action"))?.let{Regex("/users/"+Regex.escape(user)+"/readings/([0-9]+)").matchEntire(it)?.groupValues?.get(1)}
                val fields=f.select("input[type=hidden][name]:not([disabled])").filter{it.trusted()}.associate{it.attr("name") to it.attr("value")}
                f.trusted() && f.attr("method").equals("post",true) && key!=null && fields["reading"]==key && fields["_method"]=="delete" && !fields["authenticity_token"].isNullOrBlank()
            }
            val key=form?.let{ao3Path(it.attr("action"))?.substringAfterLast('/')}
            ArchiveEntry(key ?: "unavailable-$index",heading?.text().orEmpty().ifBlank{"Unavailable work"},item.select("h4.viewed").firstOrNull{it.trusted()}?.text().orEmpty(),heading?.let(::entryTarget).orEmpty(),if(key!=null)listOf("Delete from history") else emptyList())
        }
        "series","bookmarks"->main.select(if(kind=="series")"ul.series.work > li.work" else "ol.bookmark > li.bookmark").filter{it.trusted()}.mapIndexed{index,item->
            val heading=item.selectFirst("h4.heading")
            val clean=item.clone();clean.select("form, ul.actions").remove()
            val key=Regex("bookmark_([0-9]+)").matchEntire(item.id())?.groupValues?.get(1)
            val editable=kind=="bookmarks" && key!=null && item.select("a[href]").any{it.trusted() && ao3Path(it.attr("href"))=="/bookmarks/$key/edit"}
            ArchiveEntry(item.id().ifBlank{"entry-$index"},heading?.text().orEmpty().ifBlank{"Unavailable work"},clean.select("blockquote, .user.tags, dl.stats, .user .meta").joinToString("\n\n"){it.text()},heading?.let(::entryTarget).orEmpty().ifBlank{if(kind=="bookmarks" && key!=null)"/bookmarks/$key" else ""},if(editable)listOf("Edit bookmark") else emptyList())
        }
        "subscriptions"->main.select("dl.subscription > dt").filter{it.trusted()}.mapIndexed{index,item->
            val form=item.nextElementSibling()?.selectFirst("form")
            val subscription=form?.let{ao3Path(it.attr("action"))}?.let{Regex("/users/"+Regex.escape(user)+"/subscriptions/([0-9]+)").matchEntire(it)?.groupValues?.get(1)}
            ArchiveEntry(subscription ?: "missing-$index",item.text(),"",entryTarget(item),if(subscription!=null)listOf("Unsubscribe") else emptyList())
        }
        else->main.select("#inbox-form li[id^=feedback_comment_]").filter{it.trusted() && it.id().matches(Regex("feedback_comment_[0-9]+"))}.map{item->
            val key=item.select("input[name='inbox_comments[]']").firstOrNull{it.trusted()}?.attr("value").orEmpty()
            val unread=item.hasClass("unread")
            ArchiveEntry(item.id().removePrefix("feedback_comment_"),item.selectFirst("h4.byline")?.text().orEmpty().ifBlank{"Unavailable comment"},item.selectFirst("blockquote.userstuff, p.message")?.text().orEmpty(),"/comments/"+item.id().removePrefix("feedback_comment_"),if(key.matches(Regex("[0-9]+")))listOf(if(unread)"Mark read" else "Mark unread","Delete from inbox") else emptyList(),key,unread)
        }
    }
    val route=archivePageRoute(kind,user,id)
    val current=main.select(".pagination .current, .pagination [aria-current=page]").firstOrNull{it.trusted()}?.text()?.toIntOrNull()?.takeIf{it in 1..1000000} ?: page
    val pages=main.select(".pagination a[href]").filter{it.trusted() && ao3Path(it.attr("href"))==route}.mapNotNull{Regex("[?&]page=([0-9]+)").find(it.attr("href"))?.groupValues?.get(1)?.toIntOrNull()?.takeIf{it in 1..1000000}}.plus(current).maxOrNull() ?: current
    return ArchivePage(title,entries,current,pages,if(kind=="series")main.select("dl.series.meta").joinToString("\n\n"){it.wholeText().trim()} else "")
}
internal fun pageAction(html:String,kind:String,user:String,id:String,page:Int,entryId:String,action:String):PageAction {
    require(html.length<=8*1024*1024){"AO3 page is too large."}
    if(kind=="history" && action=="Clear history") {
        require(ArchiveParser.sessionIdentity(html)==user){"AO3 could not verify this account."}
        val path="/users/$user/readings/clear"
        val form=Jsoup.parse(html).select("form").firstOrNull{it.trusted() && ao3Path(it.attr("action"))==path && it.attr("method").equals("post",true)} ?: error("AO3 did not return a history-clearing form.")
        val fields=form.select("input[type=hidden][name]:not([disabled])").filter{it.trusted()}.associate{it.attr("name") to it.attr("value")}
        val token=fields["authenticity_token"];require(!token.isNullOrBlank() && "_method" !in fields)
        return PageAction(path,mapOf("authenticity_token" to token))
    }
    val parsed=parseArchivePage(html,kind,user,id,page)
    val entry=parsed.entries.singleOrNull{it.id==entryId} ?: error("This entry changed. Refresh the list.")
    require(action in entry.actions){"This action is unavailable."}
    val main=Jsoup.parse(html).selectFirst("#main")!!
    if(kind=="subscriptions" || kind=="history") {
        val path="/users/$user/${if(kind=="history")"readings" else "subscriptions"}/$entryId"
        val form=main.select("form").firstOrNull{it.trusted() && ao3Path(it.attr("action"))==path && it.attr("method").equals("post",true)} ?: error("Subscription form unavailable.")
        val fields=form.select("input[type=hidden][name]:not([disabled])").filter{it.trusted() && it.attr("name") in (if(kind=="history")setOf("authenticity_token","_method","reading") else setOf("authenticity_token","_method"))}.associate{it.attr("name") to it.attr("value")}
        require(fields["_method"]=="delete" && !fields["authenticity_token"].isNullOrBlank())
        if(kind=="history")require(fields["reading"]==entryId)
        return PageAction(if(kind=="history")"$path?page=$page" else path,fields)
    }
    require(kind=="inbox")
    val form=main.selectFirst("form#inbox-form") ?: error("Inbox form unavailable.")
    val path=ao3Path(form.attr("action"));require(path=="/users/$user/inbox" && form.attr("method").equals("post",true))
    val fields=form.select("input[type=hidden][name]:not([disabled])").filter{it.trusted() && it.attr("name") in (if(kind=="history")setOf("authenticity_token","_method","reading") else setOf("authenticity_token","_method"))}.associate{it.attr("name") to it.attr("value")}.toMutableMap()
    require(fields["_method"]=="put" && !fields["authenticity_token"].isNullOrBlank())
    val key=when(action){"Mark read"->"read";"Mark unread"->"unread";else->"delete"}
    val button=form.select("input[type=submit][name]:not([disabled]), button[name]:not([disabled])").firstOrNull{it.trusted() && it.attr("name")==key} ?: error("Inbox action unavailable.")
    fields[key]=button.attr("value");fields["inbox_comments[]"]=entry.selection
    val uri=URI(Archive.BASE).resolve(form.attr("action"))
    return PageAction(uri.rawPath+(uri.rawQuery?.let{"?$it"} ?: ""),fields)
}
