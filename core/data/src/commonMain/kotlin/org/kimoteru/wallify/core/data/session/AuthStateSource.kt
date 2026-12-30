package org.kimoteru.wallify.core.data.session

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import org.koin.core.annotation.Singleton

/** Makes the `state` of a sign-in: the mark by which the app knows the answer to its own request. */
fun interface AuthStateSource {

    /** A new value that nobody can guess. */
    fun next(): String
}

/** [AuthStateSource] of two random UUIDs, which the standard library takes from a secure random generator. */
@Singleton
class RandomAuthStateSource : AuthStateSource {

    @OptIn(ExperimentalUuidApi::class)
    override fun next(): String = Uuid.random().toHexString() + Uuid.random().toHexString()
}