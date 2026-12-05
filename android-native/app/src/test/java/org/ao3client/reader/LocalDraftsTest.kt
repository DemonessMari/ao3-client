package org.ao3client.reader

import org.junit.Test
import org.junit.Rule
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder

class LocalDraftsTest {
 @get:Rule val folder=TemporaryFolder()
 @Test fun processRestartRestoresWritingAndPrivacyChoicesWithoutCredentials(){
  val root=folder.newFolder();val store=LocalDrafts(root)
  store.save(LocalDraft("Writer","tools|/works/new",mapOf("work[title]" to listOf("Private draft"),"work[chapter_attributes][content]" to listOf("Unsent 世界"),"work[restricted]" to listOf("1"),"authenticity_token" to listOf("SECRET"),"user[password]" to listOf("PASSWORD"),"work[image]" to listOf("/private/file")),true))
  val text=root.listFiles()!!.single().readText();assertFalse(text.contains("SECRET"));assertFalse(text.contains("PASSWORD"));assertFalse(text.contains("/private/file"))
  val restored=LocalDrafts(root).load("Writer","tools|/works/new")!!;assertEquals(listOf("Unsent 世界"),restored.fields["work[chapter_attributes][content]"]);assertEquals(listOf("1"),restored.fields["work[restricted]"]);assertTrue(restored.uncertain)
  assertNull(store.load("Other","tools|/works/new"));assertEquals(1,store.export("Writer").getJSONArray("drafts").length());assertEquals(0,store.export("Other").getJSONArray("drafts").length())
 }
 @Test fun clearingOneAccountDoesNotDeleteAnotherAndCorruptionIsPreserved(){
  val root=folder.newFolder();val store=LocalDrafts(root)
  for(user in listOf("Writer","Other"))store.save(LocalDraft(user,"comment|7",mapOf("comment[content]" to listOf(user))))
  store.clear("Writer");assertNull(store.load("Writer","comment|7"));assertNotNull(store.load("Other","comment|7"))
  root.listFiles()!!.single().writeText("damaged text");assertThrows(IllegalStateException::class.java){store.load("Other","comment|7")};assertEquals("damaged text",root.listFiles()!!.single().readText());assertTrue(root.listFiles()!!.single().name.contains("corrupt"))
 }
 @Test fun oversizedSaveDoesNotOverwriteTheLastRecoverableDraft(){
  val store=LocalDrafts(folder.newFolder());store.save(LocalDraft("Writer","editor",mapOf("work[title]" to listOf("Kept"))))
  assertThrows(IllegalArgumentException::class.java){store.save(LocalDraft("Writer","editor",mapOf("work[chapter_attributes][content]" to listOf("x".repeat(8*1024*1024)))))}
  assertEquals(listOf("Kept"),store.load("Writer","editor")!!.fields["work[title]"])
 }
 @Test fun writingListSurvivesRestartAndKeepsGuestAndAccountsSeparate(){
  val root=folder.newFolder();val store=LocalDrafts(root)
  val target="writing|12345678-1234-1234-1234-123456789abc"
  for(owner in listOf("","Writer","Other"))store.save(LocalDraft(owner,target,mapOf("work[title]" to listOf(owner.ifBlank{"Guest"}),"work[content]" to listOf("<p>Text 世界</p>"))))
  store.save(LocalDraft("Writer","tools|/works/new",mapOf("work[title]" to listOf("Posting form"))))
  val restarted=LocalDrafts(root)
  assertEquals("Guest",restarted.writing("").single().fields["work[title]"]!!.single())
  assertEquals("Writer",restarted.writing("Writer").single().fields["work[title]"]!!.single())
  assertEquals(2,restarted.export("Writer").getJSONArray("drafts").length())
  restarted.clear("Writer");assertTrue(restarted.writing("Writer").isEmpty());assertEquals(1,restarted.writing("Other").size);assertEquals(1,restarted.writing("").size)
 }
}
