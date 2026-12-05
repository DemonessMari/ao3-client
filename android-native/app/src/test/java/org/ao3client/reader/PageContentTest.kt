package org.ao3client.reader
import org.junit.Assert.*
import org.junit.Test
class PageContentTest {
 @Test fun headingsImagesLinksAndParagraphsStayInDocumentOrder(){
  val blocks=pageBlocks("<h2>Title</h2><p>Before <b>bold</b><img src='pictures/art.png' alt='Art'>after</p><ul><li>One</li><li>Two</li></ul><script>bad()</script>","/admin_posts/123")
  assertEquals(listOf("heading","paragraph","image","paragraph","paragraph","paragraph"),blocks.map{it.kind});assertEquals("https://archiveofourown.org/admin_posts/pictures/art.png",blocks[2].source)
  assertTrue(blocks[1].html.contains("<b>bold</b>"));assertTrue(blocks[4].html.startsWith("• "));assertFalse(blocks.any{it.html.contains("bad()")})
 }
 @Test fun nativeToolsRetainBodyImagesAndArticleHeadings(){
  val page=NativeTools.parse("<nav id='greeting'><a href='/users/login'>Log In</a></nav><div id='main'><h2 class='heading'>News</h2><h2><a href='/admin_posts/12'>Story</a></h2><p>Intro</p><img src='https://example.com/art.png'></div>","/admin_posts","")
  assertTrue(page.contentHtml.contains("Story"));assertTrue(page.contentHtml.contains("art.png"));assertFalse(page.contentHtml.contains(">News<"));assertTrue(pageBlocks(page.contentHtml,page.source).any{it.kind=="image"})
 }
 @Test fun imagesBecomeBookPagesWithoutLosingTextOrOffsets(){
  val chapter=Chapter("One","Before\n\n[Art]\n\nAfter",html="<p>Before</p><p><img src='https://example.com/art.png' alt='Art'></p><p>After</p>")
  val images=chapterImages(chapter);assertEquals(1,images.size);val pages=paginateIllustratedBook(chapter.text,images){chunk,_->chunk.length}
  assertEquals(listOf("Before","[Art]","After"),pages.map{it.text});assertEquals("https://example.com/art.png",pages[1].image);pages.forEach{assertEquals(it.text,chapter.text.substring(it.offset,it.offset+it.text.length))}
 }
 @Test fun imagesCanLoadWithoutAllowingStylesOrScripts(){
  val html=formattedDocument(Chapter("One","",html="<img src='https://example.com/a.png'><script>alert(1)</script>"),"#fff","#000",18,1.6,20,images=true)
  assertTrue(html.contains("img-src data: https:"));assertTrue(html.contains("style-src 'unsafe-inline';"));assertTrue(html.contains("a.png"));assertFalse(html.contains("<script>"));assertTrue(html.contains("frame-src 'none'"))
 }
 @Test fun newsArticlesHaveSeparateBoundedPreviewsAndRealPagination(){
  val html=javaClass.classLoader!!.getResource("news-index.html")!!.readText();val page=NativeTools.parse(html,"/admin_posts","");val entries=newsArticles(page.contentHtml)
  assertEquals(listOf("Story heading","Second story"),entries.map{it.title});assertEquals("/admin_posts/101",entries.first().target);assertEquals("5 Dec 2026",entries.first().date);assertFalse(entries.first().excerpt.contains("FULL_BODY_SENTINEL"));assertTrue(entries.first().excerpt.length<=281);assertEquals(null to "/admin_posts?page=2",newsPageLinks(page));assertEquals("/admin_posts?page=1" to "/admin_posts?page=3",newsPageLinks(page.copy(source="/admin_posts?page=2")));assertEquals("/admin_posts",newsPageLinks(page.copy(source="/admin_posts?page=2",links=listOf("News" to "/admin_posts")+page.links.filter{it.second!="/admin_posts?page=1"})).first)
 }
}
