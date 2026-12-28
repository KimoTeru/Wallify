package org.kimoteru.wallify.core.network.monitor

import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ReachabilityPollTest {

    private var isOnline = true
    private var checks = 0

    @Test
    fun connectionIsCheckedEveryFiveSeconds() = runTest {
        val poll = ReachabilityPoll(backgroundScope, ::check)
        assertTrue(poll.isReachable.value)

        isOnline = false
        poll.start()
        runCurrent()
        assertFalse(poll.isReachable.value)

        isOnline = true
        advanceTimeBy(5_001)
        assertTrue(poll.isReachable.value)
        assertEquals(2, checks)
    }

    @Test
    fun secondStartChecksNothingAndStopEndsTheChecks() = runTest {
        val poll = ReachabilityPoll(backgroundScope, ::check)

        repeat(2) { poll.start() }
        runCurrent()
        assertEquals(1, checks)

        poll.stop()
        advanceTimeBy(60_000)
        assertEquals(1, checks)

        poll.start()
        runCurrent()
        assertEquals(2, checks)
    }

    @Test
    fun addressIsReachableWhileSomebodyListensThere() {
        val server = ServerSocket(0, 1, InetAddress.getLoopbackAddress())
        val address = InetSocketAddress(server.inetAddress, server.localPort)
        assertTrue(isReachable(address))

        server.close()
        assertFalse(isReachable(address))
    }

    private fun check(): Boolean {
        checks++
        return isOnline
    }
}