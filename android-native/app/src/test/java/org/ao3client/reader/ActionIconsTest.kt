package org.ao3client.reader

import org.junit.Assert.*
import org.junit.Test
class ActionIconsTest {
 @Test fun smallReleasePolishDistinguishesViewingManagingAndRestoring(){
  for((a,b) in listOf("Sepia" to "My works","Author notes" to "My works","Original formatting" to "Author notes","View formatted preview" to "Original formatting","Library" to "Collections","Manage works" to "Assignments","Challenge sign-ups" to "Edit profile","Reset image adjustments" to "Refresh"))assertNotSame("$a / $b",ActionIcons.forLabel(a),ActionIcons.forLabel(b))
  assertSame(ActionIcons.download,ActionIcons.forLabel("Save export"));assertSame(ActionIcons.undo,ActionIcons.forLabel("Show original"))
 }

 @Test fun reviewedCommandsKeepDistinctMeanings(){
  for((a,b) in listOf("Choose local picture" to "Use AO3 picture","Post a work" to "Drafts","Drafts" to "Manage works","Blocked users" to "Muted users","Export library backup" to "Share","Clear profile picture cache" to "Refresh","Collections" to "Series"))assertNotSame("$a / $b",ActionIcons.forLabel(a),ActionIcons.forLabel(b))
  assertSame(ActionIcons.download,ActionIcons.forLabel("Export skin"))
  for(label in listOf("Left · Previous page","Center · Show/hide controls","Right · Next page","Volume up · System volume","AO3 home","Clear website sign-in","Use website sign-in in reader"))assertNotNull(label,ActionIcons.forLabel(label))
 }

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
 @Test fun relatedControlsUseSpecificIcons(){
  assertSame(ActionIcons.eye,ActionIcons.forLabel("Image vision mode"));assertSame(ActionIcons.picture,ActionIcons.forLabel("Profile pictures"))
  for(label in listOf("Recent","Offline","Favorites","Bookmarks","Left","Center","Right","Justified"))assertNotNull(label,ActionIcons.forLabel(label))
  for((a,b) in listOf("Image vision mode" to "Image adjustments","Filters" to "Image adjustments","Reading history" to "Mark for later","Assignments" to "Claims","Invitations" to "Inbox","Bookmark work" to "Add bookmark","Reading appearance" to "Reading settings","Light" to "Dark","Co-creator requests" to "View my profile"))assertNotSame("$a / $b",ActionIcons.forLabel(a),ActionIcons.forLabel(b))
 }
 @Test fun familiarActionsHaveIconsWithoutDecoratingArbitraryText(){
  for(label in listOf("Report abuse","Read aloud","Reading appearance","Fullscreen reading","Text only","Translate chapter to en","Give guest kudos","Original formatting","Delete from history","Save full fic as text","Inbox","Sign out","Check native sign-in","Account details","My profile","My AO3 bookmarks","Subscriptions","Marked for Later","AO3 reading history","My works"))assertNotNull(label,ActionIcons.forLabel(label))
  assertEquals(ActionIcons.forLabel("Report abuse"),ActionIcons.forLabel(" REPORT ABUSE "));assertNull(ActionIcons.forLabel("A story about bookmarks"));assertNull(ActionIcons.forLabel("Subscribed yesterday"));assertNull(ActionIcons.forLabel("Chapter 1"))
 }
}
