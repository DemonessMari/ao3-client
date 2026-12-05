package org.ao3client.reader

import android.graphics.Bitmap
import android.graphics.Color
import android.app.NotificationManager
import android.content.Context
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.cancel
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],manifest=Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MaintenanceFeaturesTest {
 private fun image():String {val b=Bitmap.createBitmap(40,20,Bitmap.Config.ARGB_8888);b.eraseColor(Color.RED);val out=ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.PNG,100,out);b.recycle();return LocalDraftImages.import(out.toByteArray().inputStream())}
 @Test fun localImageSurvivesVisualEditingRecoveryAndExport(){
  val url=image();val html="<p>Before</p><p><img src=\"$url\" alt=\"Art\" width=\"40\"></p><p>After</p>"
  assertTrue(AuthoringText.supported(html));val value=AuthoringText.html(AuthoringText.parse(html));assertTrue(value.contains(url));assertTrue(value.contains("alt=\"Art\""));assertTrue(value.contains("Before"));assertEquals(Color.RED,LocalDraftImages.decode(url)!!.getPixel(0,0))
  val text=AuthoringText.parse(html);val span=text.getSpans(0,text.length,AuthorImage::class.java).single();val paint=android.graphics.Paint();val metrics=android.graphics.Paint.FontMetricsInt();val width=span.getSize(paint,text,0,1,metrics);assertTrue(metrics.ascent<0);val canvasImage=Bitmap.createBitmap(width,-metrics.ascent,Bitmap.Config.ARGB_8888);span.draw(android.graphics.Canvas(canvasImage),text,0,1,0f,0,-metrics.ascent,-metrics.ascent,paint);assertEquals(Color.RED,canvasImage.getPixel(width/2,canvasImage.height/2));canvasImage.recycle()
  val root=Files.createTempDirectory("draft-images").toFile();try{val store=LocalDrafts(root);val draft=LocalDraft("Reader","writing|123",mapOf("work[content]" to listOf(value)));store.save(draft);assertEquals(draft,store.load(draft.owner,draft.target));assertTrue(store.export("Reader").toString().contains("base64"))}finally{root.deleteRecursively()}
 }
 @Test fun invalidImagesDoNotLoadAndPublishingKeepsLocalDraft(){
  assertNull(LocalDraftImages.decode("data:image/svg+xml;base64,YQ=="));assertNull(LocalDraftImages.decode("data:image/png;base64,YQ=="));assertTrue(LocalDraftImages.contains("<img src='file:///tmp/art.png'>"));assertFalse(LocalDraftImages.contains("<img src='https://example.org/art.png'>"))
  val vm=ClientState(RuntimeEnvironment.getApplication(),false);try{vm.newWriting("Art","<img src='${image()}'>");val body=vm.writingBody;vm.prepareWriting();assertEquals(LocalDraftImages.postingMessage,vm.error);assertEquals(body,vm.writingBody);assertEquals("writing",vm.screen)}finally{vm.discardAllDrafts();vm.viewModelScope.cancel()}
 }
 @Test fun countsAreAuthoritativeAndAlertsAvoidDuplicatesAndOtherAccounts(){
  val app=RuntimeEnvironment.getApplication();val prefs=app.getSharedPreferences("inbox-tests",Context.MODE_PRIVATE);prefs.edit().clear().putString("sessionUsername","Reader").putBoolean("inboxAlerts",true).commit()
  Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
  val manager=app.getSystemService(NotificationManager::class.java);manager.cancelAll()
  fun page(count:Int,id:String)=ArchivePage("My Inbox (100 comments, $count unread)",listOf(ArchiveEntry(id,"", "",unread=true)),1,10)
  InboxAlerts.record(app,prefs,"Reader",page(9,"1"),true);assertEquals(9,InboxAlerts.count(prefs,"Reader"));assertEquals(0,manager.activeNotifications.size)
  InboxAlerts.record(app,prefs,"Reader",page(9,"1"),true);assertEquals(0,manager.activeNotifications.size)
  InboxAlerts.record(app,prefs,"Reader",page(9,"2"),true);assertEquals(1,manager.activeNotifications.size)
  manager.cancelAll();InboxAlerts.record(app,prefs,"Other",page(50,"3"),true);assertNull(InboxAlerts.count(prefs,"Other"));assertEquals(0,manager.activeNotifications.size)
  InboxAlerts.record(app,prefs,"Reader",page(0,""),false);assertEquals(0,InboxAlerts.count(prefs,"Reader"));assertEquals(1004,InboxAlerts.unread("My Inbox (1,200 comments, 1,004 unread)"));assertNull(InboxAlerts.unread("Inbox"))
 }
 @Test fun disabledAlertsDoNotScheduleBackgroundWork(){
  val app=RuntimeEnvironment.getApplication();val prefs=app.getSharedPreferences("native-reader",Context.MODE_PRIVATE);prefs.edit().putString("sessionUsername","Reader").putBoolean("inboxAlerts",false).commit();InboxAlerts.foreground=false;InboxAlerts.schedule(app)
  assertNull(app.getSystemService(android.app.job.JobScheduler::class.java).getPendingJob(InboxAlerts.jobId));prefs.edit().putBoolean("inboxAlerts",true).commit();InboxAlerts.schedule(app);val job=app.getSystemService(android.app.job.JobScheduler::class.java).getPendingJob(InboxAlerts.jobId);assertNotNull(job);assertEquals(InboxAlerts.interval,job!!.intervalMillis);InboxAlerts.clear(app);prefs.edit().clear().commit()
 }
 @Test fun inboxChecksRespectIntervalCooldownAndOptOut()=kotlinx.coroutines.runBlocking {
  val app=RuntimeEnvironment.getApplication();val prefs=app.getSharedPreferences("inbox-throttle-tests",Context.MODE_PRIVATE);var calls=0;val archive=Archive(prefs,{calls++;error("Unexpected request")});val user="Reader";prefs.edit().putString("sessionUsername",user).putLong(InboxAlerts.key(user)+"-checked",System.currentTimeMillis()).commit()
  InboxAlerts.check(app,prefs,archive,user);assertEquals(0,calls)
  prefs.edit().remove(InboxAlerts.key(user)+"-checked").putLong("networkCooldownUntil",System.currentTimeMillis()+3600000).commit();InboxAlerts.check(app,prefs,archive,user);assertEquals(0,calls)
  prefs.edit().remove("networkCooldownUntil").putBoolean("inboxAlerts",false).commit();InboxAlerts.foreground=false;InboxAlerts.check(app,prefs,archive,user,true);assertEquals(0,calls);prefs.edit().clear().commit();Unit
 }

}
