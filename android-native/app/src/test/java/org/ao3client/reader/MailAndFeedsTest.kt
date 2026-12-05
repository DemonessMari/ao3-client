package org.ao3client.reader

import org.junit.Assert.*
import org.junit.Test
import java.util.Properties
import javax.mail.Session
import javax.mail.internet.MimeMessage

class MailAndFeedsTest{
 @Test fun feedUrlsCannotTargetOtherHostsOrAccountRoutes(){
  assertEquals("/tags/World/feed.atom",followingFeedPath("https://archiveofourown.org/tags/World/feed.atom"));assertNull(followingFeedPath("https://evil.example/tags/World/feed.atom"));assertNull(followingFeedPath("https://archiveofourown.org@evil.example/tags/World/feed"));assertNull(followingFeedPath("/users/Writer/inbox"));assertNull(followingFeedPath("http://archiveofourown.org/tags/World/feed"))
 }
 @Test fun atomUpdatesKeepWorkIdentityAndTimestampAndIgnoreExternalLinks(){
  val xml="""<feed xmlns="http://www.w3.org/2005/Atom"><entry><title>Updated work</title><updated>2026-12-05T12:00:00Z</updated><link href="https://archiveofourown.org/works/123"/></entry><entry><title>External</title><link href="https://example.org/works/42"/></entry></feed>"""
  val entries=parseFollowingFeed(xml,"/tags/World/feed");assertEquals(1,entries.size);assertEquals("/works/123",entries.single().target);assertEquals("2026-12-05T12:00:00Z",entries.single().updated);assertEquals(entries,readFeedUpdates(feedUpdatesJson(entries)))
 }
 @Test fun mimePrefersHtmlAndExcludesAttachments(){
  val raw="From: Writer <writer@example.org>\r\nSubject: Update\r\nMIME-Version: 1.0\r\nContent-Type: multipart/mixed; boundary=outer\r\n\r\n--outer\r\nContent-Type: multipart/alternative; boundary=inner\r\n\r\n--inner\r\nContent-Type: text/plain; charset=UTF-8\r\n\r\nPlain text\r\n--inner\r\nContent-Type: text/html; charset=UTF-8\r\n\r\n<p>HTML <strong>text</strong></p>\r\n--inner--\r\n--outer\r\nContent-Type: text/plain\r\nContent-Disposition: attachment; filename=secret.txt\r\n\r\nAttachment secret\r\n--outer--\r\n"
  val message=MimeMessage(Session.getInstance(Properties()),raw.byteInputStream());val html=mailPartHtml(message);assertTrue(html.contains("<strong>text</strong>"));assertFalse(html.contains("Plain text"));assertFalse(html.contains("Attachment secret"));assertNotNull(mailHost("imap.gmail.com"));assertNull(mailHost("imap.example.org\r\nLOGOUT"))
 }
}
