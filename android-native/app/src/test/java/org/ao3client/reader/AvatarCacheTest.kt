package org.ao3client.reader

import kotlinx.coroutines.*
import org.junit.Test
import org.junit.Assert.*

class AvatarCacheTest {
    private val key=AvatarKey("Writer","Writer",null,0)
    @Test fun revisitingSharesTheLoadedPictureAndChecksOnlyAfterAnHour()=runBlocking {
        var time=0L;var requests=0;val cache=AvatarCache<String>({it.length},{time})
        suspend fun load()=cache.load(key){requests++;"picture$requests"}
        assertEquals("picture1",load());assertEquals("picture1",cache.peek(key));repeat(5){load()};assertEquals(1,requests)
        time=3_600_000;assertEquals("picture2",load());assertEquals(2,requests)
    }
    @Test fun failedRefreshKeepsTheImageAndBacksOff()=runBlocking {
        var time=0L;var requests=0;val cache=AvatarCache<String>({it.length},{time})
        cache.load(key){"picture"};time=3_600_000
        repeat(5){assertEquals("picture",cache.load(key){requests++;error("Offline")})};assertEquals(1,requests)
        time+=300_000;cache.load(key){requests++;error("Offline")};assertEquals(2,requests)
    }
    @Test fun accountChangesAndLateRequestsCannotRestoreOldPictures()=runBlocking {
        val cache=AvatarCache<String>({it.length});val entered=CompletableDeferred<Unit>();val release=java.util.concurrent.CountDownLatch(1)
        val job=async(Dispatchers.Default){cache.load(key){entered.complete(Unit);release.await();"old"}}
        entered.await();cache.clear();release.countDown();job.await();assertNull(cache.peek(key))
        cache.load(key){"first"};assertNull(cache.peek(key.copy(viewer="Other")));assertNull(cache.peek(key.copy(revision=1)))
    }
    @Test fun simultaneousViewsShareRequestsAndMemoryIsBounded()=runBlocking {
        val cache=AvatarCache<String>({it.length},maxBytes=8);var count=0
        coroutineScope{repeat(5){async(Dispatchers.Default){cache.load(key){Thread.sleep(25);count++;"image"}}}};assertEquals(1,count)
        cache.load(key.copy(user="Other")){"other"};assertNull(cache.peek(key));assertEquals("other",cache.peek(key.copy(user="Other")))
    }
}
