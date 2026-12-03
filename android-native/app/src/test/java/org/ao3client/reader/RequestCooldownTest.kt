package org.ao3client.reader
import org.junit.Test
import org.junit.Assert.*
class RequestCooldownTest {
 @Test fun deltaAndHttpDateDelayRequestsWithoutRetrying(){
  var time=0L;val gate=RequestCooldown{time};gate.check();gate.observe(429,"90");assertThrows(IllegalStateException::class.java){gate.check()};time=90_000;gate.check()
  gate.observe(429,"Thu, 1 Jan 1970 00:03:00 GMT");time=179_999;assertThrows(IllegalStateException::class.java){gate.check()};time=180_000;gate.check()
 }
 @Test fun missingOrBrokenHeadersBackOffAndSuccessDoesNotShortenTheDelay(){
  var time=0L;val gate=RequestCooldown{time};gate.observe(429,"bad");gate.observe(200,null);time=59_999;assertThrows(IllegalStateException::class.java){gate.check()};time=60_000;gate.check()
 }
}
