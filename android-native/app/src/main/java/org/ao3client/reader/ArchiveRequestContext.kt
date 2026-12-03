package org.ao3client.reader

import kotlinx.coroutines.Job
import kotlinx.coroutines.ThreadContextElement
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

internal class ArchiveRequestContext:ThreadContextElement<Job?>,AbstractCoroutineContextElement(Key) {
    companion object Key:CoroutineContext.Key<ArchiveRequestContext> {
        private val active=ThreadLocal<Job?>()
        fun check(){active.get()?.ensureActive()}
    }
    override fun updateThreadContext(context:CoroutineContext):Job?=active.get().also{active.set(context[Job])}
    override fun restoreThreadContext(context:CoroutineContext,oldState:Job?){active.set(oldState)}
}
