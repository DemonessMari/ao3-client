package org.ao3client.reader

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.*
import android.text.style.*
import org.jsoup.Jsoup
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.nodes.Element

internal class AuthorHeading(val level:Int):RelativeSizeSpan(when(level){1->2f;2->1.5f;3->1.17f;4->1f;5->.83f;else->.67f})
internal class AuthorQuote(val depth:Int):QuoteSpan()
internal class AuthorAlignment(val value:String):AlignmentSpan.Standard(when(value){"center"->Layout.Alignment.ALIGN_CENTER;"right"->Layout.Alignment.ALIGN_OPPOSITE;else->Layout.Alignment.ALIGN_NORMAL})
internal class AuthorDirection(val rtl:Boolean):ParagraphStyle
internal class AuthorBidiMarker
internal class AuthorImage(val url:String,val alt:String,val width:String="",val height:String=""):ReplacementSpan() {
    private val bitmap by lazy {LocalDraftImages.decode(url)}
    private val density get()=android.content.res.Resources.getSystem().displayMetrics.density
    private fun size():Pair<Int,Int>?=bitmap?.let{b->val w=(width.toIntOrNull() ?: b.width)*density;val h=height.toIntOrNull()?.times(density) ?: (w*b.height/b.width);val scale=minOf(1f,260*density/w,360*density/h);(w*scale).toInt().coerceAtLeast(1) to (h*scale).toInt().coerceAtLeast(1)}
    private fun label()=if(alt.isBlank())"[Image]" else "[Image: ${alt.take(60)}]"
    override fun getSize(p:Paint,text:CharSequence,start:Int,end:Int,fm:Paint.FontMetricsInt?):Int {val s=size();if(s!=null){fm?.apply{ascent=-s.second;descent=0;top=ascent;bottom=0};return s.first};return p.measureText(label()).toInt().coerceIn(40,400)}
    override fun draw(c:Canvas,text:CharSequence,start:Int,end:Int,x:Float,top:Int,y:Int,bottom:Int,p:Paint){val s=size();val b=bitmap;if(s!=null && b!=null){c.drawBitmap(b,null,android.graphics.RectF(x,(y-s.second).toFloat(),x+s.first,y.toFloat()),p);return};c.save();c.clipRect(x,top.toFloat(),x+getSize(p,text,start,end,null),bottom.toFloat());c.drawText(label(),x,y.toFloat(),p);c.restore()}
}
internal class AuthorRule:ReplacementSpan() {
    override fun getSize(p:Paint,text:CharSequence,start:Int,end:Int,fm:Paint.FontMetricsInt?)=120
    override fun draw(c:Canvas,text:CharSequence,start:Int,end:Int,x:Float,top:Int,y:Int,bottom:Int,p:Paint){val middle=(top+bottom)/2f;c.drawLine(x,middle,x+120,middle,p)}
}
internal class AuthorList(val ordered:Boolean,val depth:Int=1,val group:Int=0):LeadingMarginSpan {
    override fun getLeadingMargin(first:Boolean)=(24*depth*android.content.res.Resources.getSystem().displayMetrics.density).toInt()
    override fun drawLeadingMargin(c:Canvas,p:Paint,x:Int,dir:Int,top:Int,baseline:Int,bottom:Int,text:CharSequence,start:Int,end:Int,first:Boolean,layout:Layout){if(first){
        var number=1
        if(ordered && text is Spanned){val plain=text.toString();var position=plain.lastIndexOf('\n',(start-1).coerceAtLeast(-1));while(position>=0){val previous=plain.lastIndexOf('\n',position-1)+1;val items=text.getSpans(previous,position,AuthorList::class.java).filter{text.getSpanStart(it)<position && text.getSpanEnd(it)>previous};if(items.any{it.depth<depth} || items.none{it.depth>=depth} || items.any{it.depth==depth && (!it.ordered || it.group!=group)})break;if(items.any{it.depth==depth && it.ordered && it.group==group})number++;position=previous-1}}
        val marker=if(ordered)"$number." else "•";c.drawText(marker,x+dir*(4+24*(depth-1))*android.content.res.Resources.getSystem().displayMetrics.density,baseline.toFloat(),p)
    }}
}
internal object AuthoringText {
    private val listGroup=java.util.concurrent.atomic.AtomicInteger(1)
    fun field(name:String)=listOf("[content]","[summary]","[notes]","[endnotes]").any{name.endsWith(it)}
    fun imageUrl(value:String)=LocalDraftImages.local(value) || value.length<=8192 && runCatching{val u=java.net.URI(value);u.scheme in setOf("http","https") && !u.host.isNullOrEmpty() && u.userInfo==null}.getOrDefault(false)
    fun supported(html:String):Boolean {
        val tags=setOf("p","br","div","span","b","strong","i","em","u","s","strike","del","sub","sup","blockquote","hr","img","h1","h2","h3","h4","h5","h6","ul","ol","li","a")
        val blocks=setOf("p","div","li","h1","h2","h3","h4","h5","h6")
        return Jsoup.parseBodyFragment(html).body().getAllElements().drop(1).all{e->
            (e.tagName()!="img" || imageUrl(e.attr("src"))) && e.tagName() in tags && e.parents().count{it.tagName() in setOf("ul","ol","blockquote")}<=8 && e.attributes().all{a->
                when {e.tagName()=="a" && a.key=="href"->true
                    e.tagName()=="img" && a.key=="src"->imageUrl(a.value)
                    e.tagName()=="img" && a.key=="alt"->true
                    e.tagName()=="img" && a.key in setOf("width","height")->a.value.matches(Regex("[0-9]{1,4}")) && a.value.toInt()>0
                    e.tagName() in blocks && a.key=="align"->a.value in setOf("left","center","right","justify")
                    e.tagName() in blocks && a.key=="dir"->a.value in setOf("ltr","rtl")
                    else->false}
            }
        }
    }
    fun pasteHtml(html:String):SpannableStringBuilder? {
        if(html.length>4*1024*1024)return null
        val body=Jsoup.parse(html).body();if(body.select("table,svg,math,iframe,object,embed,form,input,textarea,video,audio").isNotEmpty())return null
        body.select("script,style,template").remove()
        for(e in body.getAllElements().drop(1).asReversed()){
            val css=e.attr("style").split(';').mapNotNull{val pair=it.split(':',limit=2);if(pair.size==2)pair[0].trim().lowercase() to pair[1].trim().lowercase() else null}.toMap()
            var content=e.html()
            if(css["font-weight"] in setOf("bold","bolder","600","700","800","900"))content="<strong>$content</strong>"
            if(css["font-style"]=="italic")content="<em>$content</em>"
            if(css["text-decoration"].orEmpty().contains("underline"))content="<u>$content</u>"
            if(css["text-decoration"].orEmpty().contains("line-through"))content="<s>$content</s>"
            if(content!=e.html())e.html(content)
            val block=e.tagName() in setOf("p","div","li","h1","h2","h3","h4","h5","h6")
            if(block && css["text-align"] in setOf("left","center","right","justify"))e.attr("align",css.getValue("text-align"))
            if(block && css["direction"] in setOf("ltr","rtl"))e.attr("dir",css.getValue("direction"))
            val allowed=when(e.tagName()){"img"->setOf("src","alt","width","height");"a"->setOf("href");else->if(block)setOf("align","dir") else emptySet()}
            for(a in e.attributes().asList())if(a.key !in allowed)e.removeAttr(a.key)
            if(e.tagName()=="font")e.unwrap()
        }
        return body.html().takeIf(::supported)?.let(::parse)
    }
    fun parse(html:String):SpannableStringBuilder {
        val out=SpannableStringBuilder();val groups=java.util.IdentityHashMap<Element,Int>()
        fun walk(n:Node) {
            if(n is TextNode){if(n.isBlank && n.parentNode()?.nodeName() in setOf("body","ul","ol","blockquote"))return;out.append(n.wholeText.replace(Regex("[\\s]+")," "));return}
            if(n !is Element)return
            val tag=n.tagName();if(tag=="br"){out.append('\u2028');return}
            if(tag=="img"){val at=out.length;out.append('\ufffc');out.setSpan(AuthorImage(n.attr("src"),n.attr("alt"),n.attr("width"),n.attr("height")),at,out.length,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);return}
            if(tag=="hr"){if(out.isNotEmpty() && out.last()!='\n')out.append('\n');val at=out.length;out.append("\ufffc\n");out.setSpan(AuthorRule(),at,at+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);return}
            val block=tag in setOf("p","div","li","blockquote","h1","h2","h3","h4","h5","h6")
            if(block && out.isNotEmpty() && out.last()!='\n')out.append('\n')
            val start=out.length;n.childNodes().forEach(::walk);val end=out.length
            val span:Any?=when(tag){"b","strong"->StyleSpan(Typeface.BOLD);"i","em"->StyleSpan(Typeface.ITALIC);"u"->UnderlineSpan();"s","strike","del"->StrikethroughSpan();"sub"->SubscriptSpan();"sup"->SuperscriptSpan();"a"->n.attr("href").takeIf{it.isNotEmpty()}?.let{URLSpan(it)};"h1","h2","h3","h4","h5","h6"->AuthorHeading(tag.drop(1).toInt());"blockquote"->AuthorQuote(n.parents().count{it.tagName()=="blockquote"}+1);else->null}
            if(span!=null && end>start)out.setSpan(span,start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if(n.hasAttr("align") && end>start)out.setSpan(AuthorAlignment(n.attr("align")),start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if(block){if(out.isEmpty() || out.last()!='\n')out.append('\n');if(tag=="li"){val parent=n.parent();val firstEnd=out.toString().indexOf('\n',start).let{if(it<0)out.length else it+1};out.setSpan(AuthorList(parent?.tagName()=="ol",n.parents().count{it.tagName() in setOf("ul","ol")},if(parent==null)0 else groups.getOrPut(parent){listGroup.getAndIncrement()}),start,firstEnd,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)}}
            if(n.hasAttr("dir") && end>start)direction(out,start,end,n.attr("dir")=="rtl")
        }
        Jsoup.parseBodyFragment(html).body().childNodes().forEach(::walk)
        if(out.endsWith("\n"))out.delete(out.length-1,out.length)
        return out
    }
    fun html(text:Spanned):String {
        val out=StringBuilder();var position=0;val lists=mutableListOf<String>();val items=mutableListOf<Boolean>();val groups=mutableListOf<Int>()
        fun closeList(){if(items.removeAt(items.lastIndex))out.append("</li>");out.append("</${lists.removeAt(lists.lastIndex)}>");groups.removeAt(groups.lastIndex)}
        fun closeAll(){while(lists.isNotEmpty())closeList()}
        fun marker(at:Int)=text[at] in setOf('\u202a','\u202b','\u202c') && text.getSpans(at,at+1,AuthorBidiMarker::class.java).any{text.getSpanStart(it)<=at && text.getSpanEnd(it)>at}
        for(line in text.toString().split('\n')) {
            val start=position;val end=start+line.length
            fun <T> spans(type:Class<T>)=text.getSpans(start,end,type).filter{if(start==end)text.getSpanStart(it)==start else text.getSpanStart(it)<end && text.getSpanEnd(it)>start}
            val item=spans(AuthorList::class.java).maxByOrNull{it.depth}
            if(item==null)closeAll() else {
                val depth=item.depth.coerceIn(1,lists.size+1);val next=if(item.ordered)"ol" else "ul"
                while(lists.size>depth)closeList()
                if(lists.size==depth && (lists.last()!=next || groups.last()!=item.group))closeList()
                if(lists.size<depth){out.append("<$next>");lists+=next;items+=false;groups+=item.group}
                if(items.last())out.append("</li>");items[items.lastIndex]=true
            }
            val quote=spans(AuthorQuote::class.java).maxOfOrNull{it.depth}?.coerceIn(0,8) ?: 0
            if(item==null)repeat(quote){out.append("<blockquote>")}
            if(spans(AuthorRule::class.java).isNotEmpty()){out.append("<hr>");if(item==null)repeat(quote){out.append("</blockquote>")};position=end+1;continue}
            val heading=spans(AuthorHeading::class.java).firstOrNull()?.level;val tag=if(item!=null)"li" else if(heading!=null)"h$heading" else "p"
            val align=spans(AuthorAlignment::class.java).lastOrNull()?.value;val direction=spans(AuthorDirection::class.java).lastOrNull()
            out.append("<$tag");if(align!=null)out.append(" align=\"$align\"");if(direction!=null)out.append(" dir=\"${if(direction.rtl)"rtl" else "ltr"}\"");out.append('>')
            if(item!=null)repeat(quote){out.append("<blockquote>")}
            var i=start
            while(i<end){val until=text.nextSpanTransition(i,end,Any::class.java).coerceAtLeast(i+1)
                fun <T> active(type:Class<T>)=text.getSpans(i,until,type).filter{text.getSpanStart(it)<until && text.getSpanEnd(it)>i}
                val image=active(AuthorImage::class.java).firstOrNull()
                if(image!=null){val imageHtml=buildString{append("<img src=\"${TextUtils.htmlEncode(image.url)}\" alt=\"${TextUtils.htmlEncode(image.alt)}\"");if(image.width.isNotEmpty())append(" width=\"${image.width}\"");if(image.height.isNotEmpty())append(" height=\"${image.height}\"");append('>')};val link=active(URLSpan::class.java).firstOrNull();out.append(if(link==null)imageHtml else "<a href=\"${TextUtils.htmlEncode(link.url)}\">$imageHtml</a>");i=until;continue}
                var value=TextUtils.htmlEncode((i until until).filterNot(::marker).joinToString(""){text[it].toString()}).replace("\u2028","<br>")
                if(value.isEmpty()){i=until;continue}
                val styles=active(StyleSpan::class.java).fold(0){a,s->a or s.style}
                if(active(SubscriptSpan::class.java).isNotEmpty())value="<sub>$value</sub>";if(active(SuperscriptSpan::class.java).isNotEmpty())value="<sup>$value</sup>"
                if(active(StrikethroughSpan::class.java).isNotEmpty())value="<s>$value</s>";if(active(UnderlineSpan::class.java).isNotEmpty())value="<u>$value</u>";if(styles and Typeface.ITALIC!=0)value="<em>$value</em>";if(styles and Typeface.BOLD!=0)value="<strong>$value</strong>"
                active(URLSpan::class.java).firstOrNull()?.let{value="<a href=\"${TextUtils.htmlEncode(it.url)}\">$value</a>"};out.append(value);i=until
            }
            if(line.isEmpty())out.append("<br>")
            if(item!=null)repeat(quote){out.append("</blockquote>")} else {out.append("</$tag>");repeat(quote){out.append("</blockquote>")}}
            position=end+1
        }
        closeAll();return out.toString()
    }
    fun insertImage(text:Editable,start:Int,end:Int,url:String,alt:String,width:String="",height:String=""){require(imageUrl(url));require(listOf(width,height).all{it.isEmpty() || it.matches(Regex("[0-9]{1,4}")) && it.toInt()>0});val at=start.coerceIn(0,text.length);val link=text.getSpans(at,end.coerceIn(at,text.length),URLSpan::class.java).firstOrNull()?.url;text.getSpans(at,end.coerceIn(at,text.length),AuthorImage::class.java).forEach{text.removeSpan(it)};text.replace(at,end.coerceIn(at,text.length),"\ufffc");text.setSpan(AuthorImage(url,alt,width,height),at,at+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);if(link!=null)text.setSpan(URLSpan(link),at,at+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)}
    fun rule(text:Editable,start:Int,end:Int){val at=start.coerceIn(0,text.length);val value=(if(at>0 && text[at-1]!='\n')"\n" else "")+"\ufffc\n";text.replace(at,end.coerceIn(at,text.length),value);val index=at+value.indexOf('\ufffc');text.setSpan(AuthorRule(),index,index+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)}
    fun direction(text:Editable,start:Int,end:Int,rtl:Boolean){
        val a=text.toString().lastIndexOf('\n',(start-1).coerceAtLeast(-1))+1;val b=text.toString().indexOf('\n',(if(end>start)end-1 else end).coerceAtMost(text.length)).let{if(it<0)text.length else it}
        val lines=mutableListOf<Pair<Int,Int>>();var line=a
        while(line<=b){val until=text.toString().indexOf('\n',line).let{if(it<0 || it>b)b else it};lines+=line to until;if(until>=b)break;line=until+1}
        for((at,last) in lines.asReversed()){
            var until=last
            for(old in text.getSpans(at,until,AuthorDirection::class.java)){
                val x=text.getSpanStart(old);val y=text.getSpanEnd(old);text.removeSpan(old)
                if(x<at)text.setSpan(AuthorDirection(old.rtl),x,at,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if(y>until)text.setSpan(AuthorDirection(old.rtl),until,y,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            for(old in text.getSpans(at,until,AuthorBidiMarker::class.java).sortedByDescending{text.getSpanStart(it)}){val x=text.getSpanStart(old);val y=text.getSpanEnd(old);text.removeSpan(old);if(x>=at && y<=until && y==x+1){text.delete(x,y);until--}}
            text.insert(until,"\u202c");text.setSpan(AuthorBidiMarker(),until,until+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.insert(at,if(rtl)"\u202b" else "\u202a");text.setSpan(AuthorBidiMarker(),at,at+1,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(AuthorDirection(rtl),at,until+2,Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        }
    }
    fun toggle(text:Spannable,start:Int,end:Int,kind:String) {
        if(start<0 || end<=start || end>text.length)return
        if(kind in setOf("Subscript","Superscript"))for(old in text.getSpans(start,end,Any::class.java).filter{if(kind=="Subscript")it is SuperscriptSpan else it is SubscriptSpan}){
            val a=text.getSpanStart(old);val b=text.getSpanEnd(old);text.removeSpan(old)
            fun copy():Any=if(old is SubscriptSpan)SubscriptSpan() else SuperscriptSpan()
            if(a<start)text.setSpan(copy(),a,start,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if(b>end)text.setSpan(copy(),end,b,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        fun matches(s:Any)=when(kind){"Bold"->s is StyleSpan && s.style==Typeface.BOLD;"Italic"->s is StyleSpan && s.style==Typeface.ITALIC;"Underline"->s is UnderlineSpan;"Subscript"->s is SubscriptSpan;"Superscript"->s is SuperscriptSpan;else->s is StrikethroughSpan}
        val old=text.getSpans(start,end,Any::class.java).filter(::matches)
        var covered=start
        for(span in old.sortedBy{text.getSpanStart(it)}){if(text.getSpanStart(span)>covered)break;covered=maxOf(covered,text.getSpanEnd(span))}
        val remove=covered>=end
        for(s in old){
            val a=text.getSpanStart(s);val b=text.getSpanEnd(s);text.removeSpan(s)
            fun copySpan():Any=when(s){is StyleSpan->StyleSpan(s.style);is UnderlineSpan->UnderlineSpan();is SubscriptSpan->SubscriptSpan();is SuperscriptSpan->SuperscriptSpan();else->StrikethroughSpan()}
            if(a<start)text.setSpan(copySpan(),a,start,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if(b>end)text.setSpan(copySpan(),end,b,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        if(!remove){val span:Any=when(kind){"Bold"->StyleSpan(Typeface.BOLD);"Italic"->StyleSpan(Typeface.ITALIC);"Underline"->UnderlineSpan();"Subscript"->SubscriptSpan();"Superscript"->SuperscriptSpan();else->StrikethroughSpan()};text.setSpan(span,start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)}
    }
    fun link(text:Spannable,start:Int,end:Int,url:String) {
        if(start<0 || end<=start || end>text.length)return
        for(old in text.getSpans(start,end,URLSpan::class.java)){val a=text.getSpanStart(old);val b=text.getSpanEnd(old);text.removeSpan(old);if(a<start)text.setSpan(URLSpan(old.url),a,start,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);if(b>end)text.setSpan(URLSpan(old.url),end,b,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)}
        if(url.isNotBlank())text.setSpan(URLSpan(url),start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    private fun cutParagraphSpan(text:Spannable,span:Any,start:Int,end:Int){
        val a=text.getSpanStart(span);val b=text.getSpanEnd(span)
        fun copy():Any=when(span){is AuthorQuote->AuthorQuote(span.depth);is AuthorAlignment->AuthorAlignment(span.value);is AuthorHeading->AuthorHeading(span.level);is AuthorList->AuthorList(span.ordered,span.depth,span.group);else->error("Unknown paragraph format")}
        text.removeSpan(span)
        if(a<start)text.setSpan(copy(),a,start,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if(b>end)text.setSpan(copy(),end,b,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
    fun paragraph(text:Spannable,start:Int,end:Int,kind:String) {
        if(start<0 || end<0)return
        val a=text.toString().lastIndexOf('\n',(start-1).coerceAtLeast(-1))+1
        val b=text.toString().indexOf('\n',(if(end>start)end-1 else end).coerceAtMost(text.length)).let{if(it<0)text.length else it}
        var line=a
        while(line<=b){val until=text.toString().indexOf('\n',line).let{if(it<0 || it>b)b else it}
            val flags=if(line==until)Spanned.SPAN_INCLUSIVE_INCLUSIVE else Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            if(kind in setOf("Left","Center","Right","Justify")){text.getSpans(line,until,AuthorAlignment::class.java).forEach{cutParagraphSpan(text,it,line,until)};text.setSpan(AuthorAlignment(kind.lowercase()),line,until,flags)}
            else if(kind=="Quote"){val old=text.getSpans(line,until,AuthorQuote::class.java);old.forEach{cutParagraphSpan(text,it,line,until)};if(old.isEmpty())text.setSpan(AuthorQuote(1),line,until,flags)}
            else if(kind in setOf("Indent","Outdent")){val old=text.getSpans(line,until,AuthorList::class.java).firstOrNull();if(old!=null){cutParagraphSpan(text,old,line,until);val depth=(old.depth+if(kind=="Indent")1 else -1).coerceAtMost(8);if(depth>0)text.setSpan(AuthorList(old.ordered,depth,old.group),line,until,flags)}}
            else {val old=text.getSpans(line,until,Any::class.java).filter{it is AuthorHeading || it is AuthorList};old.forEach{cutParagraphSpan(text,it,line,until)}
            if(kind=="Heading")text.setSpan(AuthorHeading(2),line,until,if(line==until)Spanned.SPAN_INCLUSIVE_INCLUSIVE else Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if(kind=="Bullets" || kind=="Numbered")text.setSpan(AuthorList(kind=="Numbered"),line,until,if(line==until)Spanned.SPAN_INCLUSIVE_INCLUSIVE else Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if(until>=b)break;line=until+1
        }
    }
}

internal class AuthorHistory(initial:Spanned) {
    private val past=java.util.ArrayDeque<SpannableString>()
    private val future=java.util.ArrayDeque<SpannableString>()
    private var current=SpannableString(initial)
    private var currentHtml=AuthoringText.html(initial)
    fun record(text:Spanned,html:String=AuthoringText.html(text)){if(html==currentHtml){current=SpannableString(text);return};past.addLast(current);current=SpannableString(text);currentHtml=html;future.clear();while(past.size>40 || past.sumOf{it.length.toLong()}+current.length>2_000_000){if(past.isEmpty())break;past.removeFirst()}}
    fun undo():SpannableString? {if(past.isEmpty())return null;future.addLast(current);current=past.removeLast();currentHtml=AuthoringText.html(current);return SpannableString(current)}
    fun redo():SpannableString? {if(future.isEmpty())return null;past.addLast(current);current=future.removeLast();currentHtml=AuthoringText.html(current);return SpannableString(current)}
}
