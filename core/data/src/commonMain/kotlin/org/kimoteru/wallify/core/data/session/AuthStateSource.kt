package org.kimoteru.wallify.core.data.session

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import org.koin.core.annotation.Singleton

fun interface AuthStateSource {

    /** Must be unguessable: by this `state` the app knows the answer to its own sign-in request. */
    fun next(): String
}

/** The standard library takes a random UUID from a secure random generator. */
@Singleton
class RandomAuthStateSource : AuthStateSource {

    @OptIn(ExperimentalUuidApi::class)
    override fun next(): String = Uuid.random().toHexString() + Uuid.random().toHexString()
}