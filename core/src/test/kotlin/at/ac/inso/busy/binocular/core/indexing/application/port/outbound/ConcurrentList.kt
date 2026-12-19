package at.ac.inso.busy.binocular.core.indexing.application.port.outbound

import java.util.Collections

/** A list that accepts calls from several threads in parallel, such as the shared list of calls that the fakes of the ports write. */
fun <T> concurrentList(): MutableList<T> = Collections.synchronizedList(mutableListOf())
