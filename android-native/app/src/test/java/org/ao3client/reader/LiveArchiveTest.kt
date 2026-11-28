package org.ao3client.reader
import org.junit.Test
import org.junit.Assert.*
import org.junit.Assume.assumeTrue

class LiveArchiveTest {
    @Test fun distinctLiveSearchesAndReadableWork() {
        assumeTrue("Set AO3_LIVE_TEST=1 for live AO3 requests", System.getenv("AO3_LIVE_TEST") == "1")
        val client = Archive(MemoryPreferences())
        val first = client.search("sherlock", 1, emptyMap())
        val second = client.search("harry potter", 1, emptyMap())
        assertTrue(first.works.isNotEmpty()); assertTrue(second.works.isNotEmpty())
        assertNotEquals(first.works.map { it.id }, second.works.map { it.id })
        val chapters = client.read(first.works.first().id).first
        assertTrue(chapters.isNotEmpty()); assertTrue(chapters.all { it.text.isNotBlank() })
        println("Live native networking: ${first.works.size} and ${second.works.size} distinct-query results; ${chapters.size} readable chapter(s).")
    }    @Test fun publicHelpAndContactPagesAreReadableWithoutSubmitting(){
        assumeTrue("Set AO3_LIVE_TEST=1 for live AO3 requests",System.getenv("AO3_LIVE_TEST")=="1")
        val client=Archive(MemoryPreferences())
        for(path in listOf("/archive_faqs","/admin_posts","/admin_posts.rss","/help/works_languages","/support","/abuse_reports/new")){
            val page=client.toolsPage(path,"");assertTrue(page.title.isNotBlank());assertTrue(page.text.isNotBlank() || page.forms.isNotEmpty());assertTrue(page.forms.filter{it.method=="post"}.all{NativeTools.guestContact(path,it.action)})
            println("Live public native page: $path; ${page.forms.size} form(s); no submission.");Thread.sleep(1000)
        }
    }

}
