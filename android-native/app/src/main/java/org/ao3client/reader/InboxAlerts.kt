package org.ao3client.reader

import android.app.*
import android.app.job.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.MessageDigest

internal object InboxAlerts {
    const val interval=30*60*1000L
    const val jobId=7302
    const val notificationId=7303
    private const val channel="ao3-inbox"
    private val lock=Mutex()
    @Volatile var foreground=false
    fun key(user:String)="inbox-"+MessageDigest.getInstance("SHA-256").digest(user.toByteArray()).joinToString(""){"%02x".format(it)}
    fun unread(title:String)=Regex("\\b([0-9][0-9,]*) unread\\b",RegexOption.IGNORE_CASE).find(title)?.groupValues?.get(1)?.replace(",","")?.toIntOrNull()
    private fun Set<String>.takeLastBounded()=toList().takeLast(1000).toSet()
    fun count(prefs:SharedPreferences,user:String?):Int?=user?.let{prefs.getInt(key(it)+"-count",-1).takeIf{n->n>=0}}
    fun record(context:Context,prefs:SharedPreferences,user:String,page:ArchivePage,alert:Boolean) {
        if(prefs.getString("sessionUsername",null)!=user)return
        val count=unread(page.title) ?: return
        val key=key(user);val old=prefs.getInt(key+"-count",-1)
        val ids=page.entries.filter{it.unread}.map{key(it.id)}.toSet();val seen=prefs.getStringSet(key+"-ids",emptySet()).orEmpty()
        val fresh=old>=0 && count>0 && (count>old || (ids-seen).isNotEmpty())
        prefs.edit().putInt(key+"-count",count).putStringSet(key+"-ids",(seen+ids).takeLastBounded()).apply()
        if(count==0)context.getSystemService(NotificationManager::class.java)?.cancel(notificationId)
        if(alert && fresh && prefs.getBoolean("inboxAlerts",false))notify(context,count)
    }
    suspend fun check(context:Context,prefs:SharedPreferences,archive:Archive,user:String,background:Boolean=false)=lock.withLock {
        if(prefs.getString("sessionUsername",null)!=user || background && (!prefs.getBoolean("inboxAlerts",false) || foreground))return@withLock
        val key=key(user)+"-checked";val now=System.currentTimeMillis();val last=prefs.getLong(key,0)
        if(now>=last && now-last<interval || prefs.getLong("networkCooldownUntil",0)>now)return@withLock
        prefs.edit().putLong(key,now).apply()
        val page=withContext(Dispatchers.IO+ArchiveRequestContext()){archive.archivePage("inbox",user,"",1,persistCookies=!background)}
        currentCoroutineContext().ensureActive()
        if(!background || !foreground)record(context,prefs,user,page,true)
    }
    private fun notify(context:Context,count:Int) {
        if(Build.VERSION.SDK_INT>=33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return
        val manager=context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(NotificationChannel(channel,"AO3 inbox",NotificationManager.IMPORTANCE_DEFAULT))
        val intent=Intent(context,MainActivity::class.java).putExtra("openInbox",true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending=PendingIntent.getActivity(context,notificationId,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.notify(notificationId,Notification.Builder(context,channel).setSmallIcon(android.R.drawable.ic_dialog_email).setContentTitle("AO3 inbox").setContentText("$count unread ${if(count==1)"message" else "messages"}").setNumber(count).setContentIntent(pending).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build())
    }
    fun schedule(context:Context) {
        val prefs=context.getSharedPreferences("native-reader",Context.MODE_PRIVATE);val scheduler=context.getSystemService(JobScheduler::class.java) ?: return
        if(!foreground && prefs.getBoolean("inboxAlerts",false) && prefs.getString("sessionUsername",null)!=null){
            if(scheduler.getPendingJob(jobId)==null)scheduler.schedule(JobInfo.Builder(jobId,ComponentName(context,InboxAlertJob::class.java)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(interval).build())
        }else scheduler.cancel(jobId)
    }
    fun clear(context:Context){context.getSystemService(JobScheduler::class.java)?.cancel(jobId);context.getSystemService(NotificationManager::class.java)?.cancel(notificationId)}
}

class InboxAlertJob:JobService() {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main)
    private var job:Job?=null
    override fun onStartJob(params:JobParameters):Boolean {
        job=scope.launch {try{val prefs=getSharedPreferences("native-reader",Context.MODE_PRIVATE);val archive=Archive(prefs);archive.rememberedUsername()?.let{InboxAlerts.check(this@InboxAlertJob,prefs,archive,it,true)}}catch(_:CancellationException){}catch(_:Exception){}finally{jobFinished(params,false)}}
        return true
    }
    override fun onStopJob(params:JobParameters):Boolean {job?.cancel();return false}
    override fun onDestroy(){scope.cancel();super.onDestroy()}
}
