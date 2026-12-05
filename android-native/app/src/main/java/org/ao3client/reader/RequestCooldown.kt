package org.ao3client.reader

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

internal class RequestCooldown(private val now:()->Long={System.currentTimeMillis()}) {
    private var until=0L
    @Synchronized fun deadline()=until
    @Synchronized fun deferUntil(value:Long){until=maxOf(until,value)}
    @Synchronized fun check(){val remaining=until-now();check(remaining<=0){"AO3 rate limit: try again in ${(remaining+999)/1000} seconds."}}
    @Synchronized fun observe(status:Int,retryAfter:String?){
        if(status!=429)return
        val time=now();val seconds=retryAfter?.trim()?.toLongOrNull()?.takeIf{it>=0}
        val date=runCatching{ZonedDateTime.parse(retryAfter,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()}.getOrNull()
        val deadline=if(seconds!=null)time+seconds.coerceAtMost((Long.MAX_VALUE-time)/1000)*1000 else date ?: time+60_000
        until=maxOf(until,time+1000,deadline)
    }
}
