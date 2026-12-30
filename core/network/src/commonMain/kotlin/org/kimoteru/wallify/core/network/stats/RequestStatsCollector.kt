package org.kimoteru.wallify.core.network.stats

import kotlinx.coroutines.flow.Flow

/**
 * The client calls [onRequest] on the thread of the request, so it only queues the record; records wait in the queue
 * until the data layer reads them.
 */
interface RequestStatsCollector {
    /** Each record is delivered once. */
    val records: Flow<RequestRecord>

    /** Safe to call from the thread of the request. */
    fun onRequest(record: RequestRecord)
}

/** [rateLimit] and [rateLimitRemaining] are `null` when the answer carries no rate limit headers. */
data class RequestRecord(
    val endpoint: String,
    val rateLimit: Int?,
    val rateLimitRemaining: Int?
)