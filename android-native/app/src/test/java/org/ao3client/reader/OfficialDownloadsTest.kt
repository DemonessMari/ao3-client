package org.ao3client.reader
import org.junit.Assert.*
import org.junit.Test
class OfficialDownloadsTest {
 @Test fun serverErrorPagesCannotBecomeEbooks() {
  OfficialDownloads.validate("%PDF-1.4 test".toByteArray(),"pdf")
  OfficialDownloads.validate(byteArrayOf(80,75,3,4),"epub")
  OfficialDownloads.validate("<html><div id='chapters'>Story</div></html>".toByteArray(),"html")
  for(format in listOf("epub","pdf","mobi","azw3","html")) {
   assertTrue(runCatching { OfficialDownloads.validate("<html>Maintenance</html>".toByteArray(),format) }.isFailure)
  }
 }
 @Test fun availableFormatsAreValidatedAndDeduplicated() {
  val html=javaClass.getResource("/official-downloads.html")!!.readText()
  val links=OfficialDownloads.parse(html,"123")
  assertEquals(listOf("epub","pdf","html","mobi","azw3"),links.map { it.format })
  assertEquals("A Story.epub",links[0].filename)
  assertTrue(links[0].url.contains("&x=1"))
  assertTrue(OfficialDownloads.parse("<p>Downloads disabled</p>","123").isEmpty())
  assertNull(OfficialDownloads.format("https://archiveofourown.org:444/downloads/123/A.pdf","123"))
  assertEquals("123",OfficialDownloads.workId("https://download.archiveofourown.org/downloads/123/A.pdf"))
  assertNull(OfficialDownloads.workId("https://download.archiveofourown.org/users/login"))
  assertNull(OfficialDownloads.workId("https://evil.example/downloads/123/A.pdf"))
 }
 private class Reply(url:java.net.URL,val status:Int,val location:String?=null):java.net.HttpURLConnection(url) {
  override fun connect(){};override fun disconnect(){};override fun usingProxy()=false
  override fun getResponseCode()=status
  override fun getHeaderField(name:String)=if(name.equals("Location",true))location else null
  override fun getContentType()="application/pdf"
  override fun getInputStream()="%PDF-1.4 fixture".byteInputStream()
 }
 @Test fun followsOfficialRedirectsWithoutSharingCookiesWithTheDownloadHost(){
  val calls=mutableListOf<Reply>();val item=OfficialDownload("pdf","https://archiveofourown.org/downloads/123/A.pdf")
  val bytes=OfficialDownloads.fetch(item,"123","native-session","test-agent"){url->Reply(url,if(calls.isEmpty())301 else 200,"https://download.archiveofourown.org/downloads/123/A.pdf?updated_at=2").also{calls+=it}}
  assertTrue(bytes.toString(Charsets.UTF_8).startsWith("%PDF-"));assertEquals(2,calls.size);assertEquals("native-session",calls[0].getRequestProperty("Cookie"));assertNull(calls[1].getRequestProperty("Cookie"));assertEquals("test-agent",calls[1].getRequestProperty("User-Agent"))
  val direct=mutableListOf<Reply>();OfficialDownloads.fetch(item.copy(url="https://download.archiveofourown.org/downloads/123/A.pdf"),"123","native-session"){Reply(it,200).also{r->direct+=r}};assertNull(direct.single().getRequestProperty("Cookie"))
 }
 @Test fun rejectsUnsafeRedirectsBeforeRequestingThemAndBoundsLoops(){
  val item=OfficialDownload("pdf","https://archiveofourown.org/downloads/123/A.pdf")
  for(target in listOf("https://evil.example/downloads/123/A.pdf","https://download.archiveofourown.org.evil.example/downloads/123/A.pdf","http://download.archiveofourown.org/downloads/123/A.pdf","https://archiveofourown.org/downloads/999/A.pdf","https://archiveofourown.org/users/login","https://download.archiveofourown.org/downloads/123/A.html","https://user@download.archiveofourown.org/downloads/123/A.pdf","https://download.archiveofourown.org:444/downloads/123/A.pdf")){
   var count=0;assertTrue(target,runCatching{OfficialDownloads.fetch(item,"123"){count++;Reply(it,302,target)}}.isFailure);assertEquals(1,count)
  }
  var count=0;assertTrue(runCatching{OfficialDownloads.fetch(item,"123"){count++;Reply(it,301,"/downloads/123/A.pdf?hop=$count")}}.isFailure);assertEquals(6,count)
  count=0;assertTrue(runCatching{OfficialDownloads.fetch(item,"123"){count++;Reply(it,301,item.url)}}.isFailure);assertEquals(1,count)
 }

}
