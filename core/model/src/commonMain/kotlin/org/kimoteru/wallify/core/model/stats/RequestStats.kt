package org.kimoteru.wallify.core.model.stats

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Requests the app sent to the backend on this device since the last reset.
 * [endpoints] are sorted by [EndpointStat.count], the most requested first. [rateLimit] comes from the last answer of
 * the backend and is `null` until the first one; it is kept across restarts.
 * [daily] holds only the recent local days of the user that had requests, the oldest first; the defaults let the
 * counters saved before a field appeared be read.
 */
@Serializable
data class RequestStats(
    @SerialName("total")
    val total: Long = 0L,

    @SerialName("endpoints")
    val endpoints: List<EndpointStat> = emptyList(),

    @SerialName("rate_limit")
    val rateLimit: RateLimit? = null,

    @SerialName("daily")
    val daily: List<DailyRequests> = emptyList()
) {
    companion object {
        /** The counters before the first request and after a reset. */
        val Empty: RequestStats = RequestStats()
    }
}

/** [day] is the local day of the user counted in days since 1970-01-01; [count] is the requests sent that day. */
@Serializable
data class DailyRequests(
    @SerialName("day")
    val day: Long,

    @SerialName("count")
    val count: Long
)

/** [endpoint] is the method and the path template, e.g. `GET /photos/{id}`. */
@Serializable
data class EndpointStat(
    @SerialName("endpoint")
    val endpoint: String,

    @SerialName("count")
    val count: Long
)

/**
 * Requests allowed per hour ([limit]) and how many of them were left ([remaining]) when the answer that brought them
 * came ([receivedAtMillis], epoch millis): the backend tells it only in answers, so it is the last known value.
 * [isEstimated] is `true` when [remaining] is a guess (the full limit assumed after the hour changed) and not taken
 * from the headers of an answer; the counters saved before the field appeared are exact.
 */
@Serializable
data class RateLimit(
    @SerialName("limit")
    val limit: Int,

    @SerialName("remaining")
    val remaining: Int,

    @SerialName("received_at")
    val receivedAtMillis: Long = 0L,

    @SerialName("is_estimated")
    val isEstimated: Boolean = false
)