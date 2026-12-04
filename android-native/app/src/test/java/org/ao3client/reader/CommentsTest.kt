package org.ao3client.reader
import org.junit.Assert.*
import org.junit.Test
class CommentsTest {
    @Test fun collapsedCommentsAreNotReportedAsAnEmptyThread(){assertTrue(runCatching{CommentParser.parse("<div id='comments_placeholder' style='display: none;'></div>")}.isFailure)}
    @Test fun managementUsesActualPermissionsAndEditKeepsHtmlAndNewlines() {
        val html=javaClass.classLoader!!.getResource("comment-managed.html")!!.readText()
        val controls=CommentManagement.controls(org.jsoup.Jsoup.parse(html),"55")
        assertEquals(setOf("Edit","Delete","Freeze thread"),controls.map{it.label}.toSet())
        assertEquals("freeze+token",controls.first{it.label=="Freeze thread"}.fields["authenticity_token"])
        assertTrue(CommentManagement.controls(org.jsoup.Jsoup.parse("<div class='userstuff'>$html</div>"),"55").isEmpty())
        val form=parseCommentForm(javaClass.classLoader!!.getResource("comment-edit.html")!!.readText())
        assertTrue(form.editing);assertEquals("First & second\n\n<em>Keep this HTML</em>",form.initialText)
        assertTrue(runCatching{parseCommentForm(javaClass.classLoader!!.getResource("comment-edit.html")!!.readText().replace("value=\"put\"","value=\"delete\""))}.isFailure)
    }
    @Test fun nestedCommentsKeepTheirOwnAuthorsAndFormsStayOutsideStoryText() {
        val nested="<ol class='thread'><li id='comment_1' class='comment'><h4 class='byline'><a href='/users/Alice'>Alice</a></h4><blockquote class='userstuff'>Parent</blockquote><ol class='thread'><li id='comment_2' class='comment'><h4 class='byline'><a href='/users/Bob'>Bob</a></h4><blockquote class='userstuff'>Reply</blockquote></li></ol></li></ol>"
        val parsed=CommentParser.parse(nested);assertEquals(2,parsed.comments.size);assertEquals("Alice",parsed.comments[0].author);assertEquals("Parent",parsed.comments[0].text);assertEquals("Bob",parsed.comments[1].author);assertEquals(1,parsed.comments[1].depth)
        val html=javaClass.classLoader!!.getResource("comment-form.html")!!.readText()
        assertTrue(runCatching {parseCommentForm("<div class='userstuff'>$html</div>")}.isFailure);assertFalse(validCommentAction("/works/123/comments?unexpected=true"))
    }
    @Test fun formsAndSubmissionResults() {
        val html=javaClass.classLoader!!.getResource("comment-form.html")!!.readText()
        val form=parseCommentForm(html)
        assertEquals("csrf+&=token",form.hidden["authenticity_token"]);assertEquals("12",form.hidden["comment[pseud_id]"])
        assertEquals(2,form.pseuds.size);assertTrue(form.notice.contains("moderated"));assertFalse(form.guest)
        assertFalse(validCommentAction("https://example.invalid/comments"));assertFalse(validCommentAction("//example.invalid/comments"))
        assertTrue(parseCommentSubmission("<div class='flash comment_notice'>Comment awaiting moderation.</div>").notice.contains("moderation"))
        assertFalse(parseCommentSubmission("<div id='errorExplanation'>Comment is too long.</div>").uncertain)
        assertTrue(parseCommentSubmission("<h1>Maintenance</h1>").uncertain)
    }
    @Test(expected=IllegalStateException::class) fun externalFormRejected() {
        parseCommentForm(javaClass.classLoader!!.getResource("comment-form.html")!!.readText().replace("/works/123/comments","https://example.invalid/comments"))
    }

    @Test fun threadsPaginationAndPrivacy() {
        val html=javaClass.classLoader!!.getResource("comments-page.html")!!.readText()
        val page=CommentParser.parse(html)
        assertEquals(3,page.comments.size);assertEquals(4,page.pages)
        val first=page.comments[0];assertEquals("101",first.id);assertEquals("Pen",first.author)
        assertTrue(first.text.contains("Hello & 世界."));assertTrue(first.text.contains("A quoted line."))
        assertFalse(first.text.contains("private@example.invalid"));assertFalse(first.text.contains("192.0.2.1"))
        assertEquals(1,page.comments[1].depth);assertEquals("Guest",page.comments[1].author)
        assertEquals("Reply text.",page.comments[1].text)
        assertTrue(page.comments[2].text.contains("deleted"))
    }
    @Test(expected=IllegalStateException::class) fun maintenanceIsNotNoComments() {CommentParser.parse("<h1>Maintenance</h1>")}
    @Test fun emptyCommentsPageIsValid() {assertTrue(CommentParser.parse("<div id='comments_placeholder'></div>").comments.isEmpty())}
}
