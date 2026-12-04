package org.ao3client.reader

import org.junit.Assert.*
import org.junit.Test
class ActionIconsTest {
 @Test fun inverseSubscriptionActionsAndBookmarkKindsHaveDistinctIcons(){
  assertSame(ActionIcons.subscribe,ActionIcons.forLabel("Subscribe to work"));assertSame(ActionIcons.subscribe,ActionIcons.forLabel("Subscribe to author"));assertSame(ActionIcons.unsubscribe,ActionIcons.forLabel("Unsubscribe from work"));assertNotSame(ActionIcons.subscribe,ActionIcons.unsubscribe)
  assertSame(ActionIcons.archiveBookmark,ActionIcons.forLabel("AO3 bookmark"));assertSame(ActionIcons.bookmark,ActionIcons.forLabel("Add bookmark"));assertNotSame(ActionIcons.archiveBookmark,ActionIcons.bookmark)
 }
 @Test fun accountAndWebsiteActionsAllHaveIcons(){
  for(label in listOf("Import a work","Account overview","Statistics","Co-creator requests","Create collection","Tag sets and nominations","Post a work","Drafts","Manage works","Series","Collections","Browse collections and challenges","Gifts","Related works","Assignments","Claims","Challenge sign-ups","Invitations","Profile pictures and pseuds","Site and work skins","Change password","Change email","Change username","Manage AO3 bookmarks","Blocked users","Muted users","AO3 bookmarks","Preferences","Skins","Browse AO3","Comment management","Reload from AO3","Open page on AO3","View formatted preview","Confirm"))assertNotNull(label,ActionIcons.forLabel(label))
 }
 @Test fun navigationAndUtilityCommandsHaveIcons(){
  for(label in listOf("Add layer","Back to reader","Block","Cancel request","Clear entire AO3 history","Clear history","Clear selection","Close player","Discard","Fandoms","Link","Load","Mute","Next chapter","Next work","OK","Open in browser","Paste","Previous chapter","Previous work","Profile picture on AO3","Read from here","Refresh","Reload","Remove","Remove image","Remove selected image","Select visible","Sign in","Sign in on AO3 website","Translate","Unlink","View series"))assertNotNull(label,ActionIcons.forLabel(label))
 }
 @Test fun familiarActionsHaveIconsWithoutDecoratingArbitraryText(){
  for(label in listOf("Report abuse","Read aloud","Reading appearance","Fullscreen reading","Text only","Translate chapter to en","Give guest kudos","Original formatting","Delete from history","Save full fic as text","Inbox","Sign out","Check native sign-in","Account details","My profile","My AO3 bookmarks","Subscriptions","Marked for Later","AO3 reading history","My works"))assertNotNull(label,ActionIcons.forLabel(label))
  assertEquals(ActionIcons.forLabel("Report abuse"),ActionIcons.forLabel(" REPORT ABUSE "));assertNull(ActionIcons.forLabel("A story about bookmarks"));assertNull(ActionIcons.forLabel("Subscribed yesterday"));assertNull(ActionIcons.forLabel("Chapter 1"))
 }
}
