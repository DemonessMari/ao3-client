package org.ao3client.reader

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class AvatarKey(val viewer:String?,val user:String,val url:String?,val revision:Int)
internal class AvatarCache<T>(private val cost:(T)->Int,private val now:()->Long={System.nanoTime()/1_000_000},private val maxBytes:Int=2*1024*1024) {
    private data class Entry<T>(val image:T?,val checked:Long,val retry:Long)
    private val entries=LinkedHashMap<AvatarKey,Entry<T>>(16,.75f,true)
    private val pending=Mutex()
    private var generation=0L
    @Synchronized fun peek(key:AvatarKey):T?=entries[key]?.image
    @Synchronized fun bytes()=entries.values.sumOf{it.image?.let(cost) ?: 0}
    @Synchronized fun confirmedEmpty(key:AvatarKey)=entries[key]?.let{it.image==null && now()-it.checked<60*60*1000L} ?: false
    @Synchronized fun clear(){generation++;entries.clear()}
    suspend fun load(key:AvatarKey,fetch:()->T?):T?=pending.withLock {
        val (old,epoch)=synchronized(this){entries[key] to generation}
        val time=now()
        if(old!=null && (time-old.checked<60*60*1000L || time<old.retry))return@withLock old.image
        try {
            val image=fetch()
            synchronized(this){if(generation==epoch)store(key,Entry(image,now(),0))}
            image
        } catch(e:kotlinx.coroutines.CancellationException){throw e}
        catch(e:Exception){synchronized(this){if(generation==epoch)store(key,Entry(old?.image,old?.checked ?: Long.MIN_VALUE/2,now()+5*60*1000L))};old?.image}
    }
    private fun store(key:AvatarKey,entry:Entry<T>){
        entries[key]=entry
        while(entries.size>16 || entries.values.sumOf{it.image?.let(cost) ?: 0}>maxBytes)entries.remove(entries.keys.first())
    }
}
