package org.ao3client.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode
import java.net.URI

internal data class PageBlock(val kind:String,val html:String="",val source:String="",val alt:String="",val level:Int=0)
internal fun pageBlocks(html:String,source:String):List<PageBlock> {
    val doc=Jsoup.parseBodyFragment(html.take(1024*1024))
    doc.select("script,style,form,input,button,textarea,select,template,.landmark,.hidden").remove()
    val base=URI(Archive.BASE).resolve(source)
    doc.select("a[href],img[src]").forEach{e->val key=if(e.tagName()=="img")"src" else "href";val raw=e.attr(key);if(!raw.startsWith("data:image/",true))runCatching{base.resolve(raw).toASCIIString()}.getOrNull()?.let{e.attr(key,it)}}
    val safe=Jsoup.parseBodyFragment(staticReadingHtml(doc.body().html()))
    val blocks=mutableListOf<PageBlock>()
    val containers=setOf("div","section","article","ul","ol","dl","table","thead","tbody","tfoot","details")
    val boundaries=containers+setOf("p","h1","h2","h3","h4","h5","h6","blockquote","pre","li","dt","dd","tr","figure","figcaption","hr")
    fun visit(parent:Element,kind:String="paragraph",link:String="",depth:Int=0) {
        if(blocks.size>=10000)return
        if(depth>64){blocks+=PageBlock("paragraph",org.jsoup.nodes.Entities.escape(parent.text()));return}
        val buffer=StringBuilder();val target=if(parent.tagName()=="a")parent.attr("href") else link
        fun flush(){if(buffer.isEmpty())return;var content=buffer.toString();buffer.clear();if(Jsoup.parseBodyFragment(content).text().isBlank())return
            if(parent.tagName()=="li"){val index=parent.elementSiblingIndex()+1;content=(if(parent.parent()?.tagName()=="ol")"$index. " else "• ")+content}
            if(target.isNotBlank())content="<a href=\"${org.jsoup.nodes.Entities.escape(target)}\">$content</a>"
            blocks+=PageBlock(kind,content,level=parent.tagName().removePrefix("h").toIntOrNull() ?: 0)
        }
        for(node in parent.childNodes())when(node){
            is TextNode->buffer.append(node.outerHtml())
            is Element->when {
                node.tagName()=="img"->{flush();val url=node.attr("src");if(url.startsWith("data:image/",true) || publicImageUrl(url)!=null)blocks+=PageBlock("image",source=url,alt=node.attr("alt"))}
                node.tagName()=="hr"->{flush();blocks+=PageBlock("rule")}
                node.tagName() in boundaries || node.selectFirst("img,p,h1,h2,h3,h4,h5,h6,ul,ol,table,blockquote")!=null->{flush();val type=when{node.tagName().matches(Regex("h[1-6]"))->"heading";node.tagName()=="blockquote"->"quote";node.tagName()=="pre"->"pre";else->"paragraph"};if(node.tagName()=="tr"){blocks+=PageBlock("paragraph",node.children().joinToString(" · "){it.html()})}else visit(node,type,target,depth+1)}
                else->buffer.append(node.outerHtml())
            }
        }
        flush()
    }
    visit(safe.body());return blocks.take(10000)
}
internal fun pageBlockText(block:PageBlock,onLink:(String)->Unit):AnnotatedString {
    val parsed=readingText(Jsoup.parseBodyFragment(block.html).body());val text=Chapter("",parsed.text,styles=parsed.styles).styledText("")
    return buildAnnotatedString {
        append(text.toString());text.spanStyles.forEach{addStyle(it.item,it.start,it.end)}
        for(span in parsed.styles)readingLink(span.url)?.let{url->addLink(LinkAnnotation.Clickable(url,TextLinkStyles(style=SpanStyle(textDecoration=androidx.compose.ui.text.style.TextDecoration.Underline))){onLink(url)},span.start,span.end)}
    }
}
@Composable internal fun PageText(block:PageBlock,onLink:(String)->Unit) {
    if(block.kind=="rule"){HorizontalDivider();return}
    val text=remember(block,onLink){pageBlockText(block,onLink)}
    val style=when(block.kind){"heading"->if(block.level<=2)MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium;"pre"->MaterialTheme.typography.bodyMedium.copy(fontFamily=androidx.compose.ui.text.font.FontFamily.Monospace);else->MaterialTheme.typography.bodyLarge}
    SelectionContainer{Text(text,Modifier.fillMaxWidth().padding(start=if(block.kind=="quote")12.dp else 0.dp),style=style,fontWeight=if(block.kind=="heading")FontWeight.SemiBold else null)}
}
private val pageImageCache=object:android.util.LruCache<String,Bitmap>(24*1024*1024){override fun sizeOf(key:String,value:Bitmap)=value.allocationByteCount}
private val imageRequests=Semaphore(4)
internal fun decodePageImage(bytes:ByteArray):Bitmap {
    require(bytes.size<=4*1024*1024 && imageMime(bytes)!=null){"Unsupported image"}
    val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
    require(bounds.outWidth in 1..32768 && bounds.outHeight in 1..32768){"Invalid image size"}
    val options=BitmapFactory.Options().apply{inSampleSize=1};while(maxOf(bounds.outWidth,bounds.outHeight)/options.inSampleSize>2048)options.inSampleSize*=2
    return BitmapFactory.decodeByteArray(bytes,0,bytes.size,options) ?: error("Image unavailable")
}
@Composable internal fun PageImage(block:PageBlock,enabled:Boolean,accessibility:ReaderAccessibility=ReaderAccessibility()) = key(block.source,enabled,accessibility){
    var done by remember{mutableStateOf(false)}
    val cached=if(enabled || block.source.startsWith("data:image/"))pageImageCache.get(block.source)else null
    val image by produceState<Bitmap?>(if(accessibility.colors=="original" && accessibility.contrast==100 && accessibility.brightness==100)cached else null){
        val raw=cached ?: loadContentImage(block.source,enabled)
        value=raw?.let{withContext(Dispatchers.Default){adjustedContentImage(it,accessibility)}};done=true
    }
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)){
        val bitmap=image
        if(bitmap!=null)Image(bitmap.asImageBitmap(),block.alt.ifBlank{"Image"},Modifier.fillMaxWidth().aspectRatio(bitmap.width.toFloat()/bitmap.height),contentScale=ContentScale.Fit)
        else {if(!done && (enabled || block.source.startsWith("data:image/")))LinearProgressIndicator(Modifier.fillMaxWidth())else Text(if(enabled || block.source.startsWith("data:image/"))"Image unavailable" else "Web images are off",style=MaterialTheme.typography.bodySmall);if(block.alt.isNotBlank())Text(block.alt,style=MaterialTheme.typography.bodySmall)}
    }
}

internal data class ChapterImage(val start:Int,val end:Int,val block:PageBlock)
internal fun chapterImages(chapter:Chapter):List<ChapterImage>{
    val images=Jsoup.parseBodyFragment(chapter.html).select("img[src]");var cursor=0
    return images.take(100).mapNotNull{image->val token="[${image.attr("alt").ifBlank{"Image"}}]";val start=chapter.text.indexOf(token,cursor);if(start<0)null else{cursor=start+token.length;ChapterImage(start,cursor,PageBlock("image",source=image.attr("src"),alt=image.attr("alt")))}}
}
internal suspend fun loadContentImage(source:String,enabled:Boolean):Bitmap? {
    if(!enabled && !source.startsWith("data:image/"))return null
    return withContext(Dispatchers.IO){imageRequests.withPermit{runCatching{pageImageCache.get(source) ?: decodePageImage(if(source.startsWith("data:image/")){require(source.length<=6*1024*1024);java.util.Base64.getDecoder().decode(source.substringAfter(','))}else fetchReadingImage(source)).also{pageImageCache.put(source,it)}}.getOrNull()}}
}
@Composable internal fun contentImage(source:String?,enabled:Boolean,accessibility:ReaderAccessibility=ReaderAccessibility()):State<Bitmap?> = key(source,enabled,accessibility){
 val cached=if(source!=null && (enabled || source.startsWith("data:image/")))pageImageCache.get(source)else null
 produceState<Bitmap?>(if(accessibility.colors=="original" && accessibility.contrast==100 && accessibility.brightness==100)cached else null){
  val raw=cached ?: source?.let{loadContentImage(it,enabled)}
  value=raw?.let{withContext(Dispatchers.Default){adjustedContentImage(it,accessibility)}}
 }
}
